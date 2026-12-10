package com.uniconnect.service;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.interfaces.Searchable;
import com.uniconnect.model.Course;
import com.uniconnect.model.Department;
import com.uniconnect.model.HeadOfDepartment;
import com.uniconnect.model.Role;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.ScheduleRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.DateTimeUtil;
import com.uniconnect.util.Validator;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The faculty directory: searching teachers, loading profiles and managing departments, courses and heads.
 */
// OOP[Interfaces]: DirectoryService implements the generic Searchable<Teacher> contract
public class DirectoryService implements Searchable<Teacher> {
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final TimeSlotRepository slots;
    private final ScheduleRepository schedules;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param users       user storage
     * @param departments department storage
     * @param slots       slot storage
     * @param schedules   class schedule storage
     * @param clock       the time source
     */
    // OOP[SOLID]: DIP - every collaborator is an interface injected by the constructor
    public DirectoryService(UserRepository users, DepartmentRepository departments, TimeSlotRepository slots,
                            ScheduleRepository schedules, Clock clock) {
        this.users = users;
        this.departments = departments;
        this.slots = slots;
        this.schedules = schedules;
        this.clock = clock;
    }

    /**
     * Lists all active teachers.
     *
     * @return the teachers
     */
    public List<Teacher> allTeachers() {
        // OOP[Lambdas and Streams]: stream filter and map turn the stored users into active Teacher objects
        return users.findByRole(Role.TEACHER).stream()
                .filter(User::isActive)
                .map(Teacher.class::cast)
                .collect(Collectors.toList());
    }

    // OOP[Polymorphism-Overloading]: three searchTeachers versions with different parameter lists
    /**
     * Searches teachers by name.
     *
     * @param name part of the name, blank for everyone
     * @return the matching teachers
     */
    public List<Teacher> searchTeachers(String name) {
        return new TeacherSearchStrategies(allTeachers()).searchTeachers(name);
    }

    /**
     * Searches teachers by name and department.
     *
     * @param name           part of the name, blank for everyone
     * @param departmentCode department code, blank for every department
     * @return the matching teachers
     */
    public List<Teacher> searchTeachers(String name, String departmentCode) {
        return new TeacherSearchStrategies(allTeachers()).searchTeachers(name, departmentCode);
    }

    /**
     * Searches teachers by name, department and a weekday on which they have a class-free hour.
     *
     * @param name           part of the name
     * @param departmentCode department code
     * @param day            the weekday, {@code null} to ignore
     * @return the matching teachers
     */
    public List<Teacher> searchTeachers(String name, String departmentCode, DayOfWeek day) {
        List<Teacher> teachers = allTeachers();
        if (day != null) {
            teachers.forEach(this::loadSchedule);
        }
        return new TeacherSearchStrategies(teachers).searchTeachers(name, departmentCode, day);
    }

    @Override
    public List<Teacher> search(String query) {
        return searchTeachers(query);
    }

    /**
     * Sorts teachers using a comparator chosen by name.
     *
     * @param teachers the teachers
     * @param sort     {@code name} (default) or {@code department}
     * @return a new sorted list
     */
    public List<Teacher> sorted(List<Teacher> teachers, String sort) {
        // OOP[Design Patterns]: Strategy pattern - the sorting rule is a Comparator picked at run time
        Comparator<Teacher> strategy = "department".equalsIgnoreCase(sort) ? Teacher.BY_DEPARTMENT : Teacher.BY_NAME;
        List<Teacher> copy = new ArrayList<>(teachers);
        copy.sort(strategy);
        return copy;
    }

    /**
     * Counts the open future slots of a teacher.
     *
     * @param teacher the teacher
     * @return number of available slots from today on
     */
    public long openSlots(Teacher teacher) {
        return slots.countAvailableFrom(teacher.getId(), DateTimeUtil.today(clock));
    }

    /**
     * Loads a teacher together with the class schedule and the consultation slots of the coming weeks.
     *
     * @param teacherId the teacher id
     * @return the teacher with schedule and slots filled in
     */
    public Teacher loadProfile(long teacherId) {
        Teacher teacher = users.findById(teacherId).filter(Teacher.class::isInstance).map(Teacher.class::cast)
                .filter(User::isActive).orElseThrow(() -> NotFoundException.of("Teacher", teacherId));
        loadSchedule(teacher);
        LocalDate today = DateTimeUtil.today(clock);
        // OOP[Composition and Aggregation]: the teacher object owns its slots and schedule entries
        slots.findByTeacherBetween(teacherId, today, today.plusDays(com.uniconnect.util.Constants.SLOT_HORIZON_DAYS))
                .forEach(teacher::addSlot);
        return teacher;
    }

    /**
     * Lists the departments with their courses and teachers.
     *
     * @return the departments ordered by code
     */
    public List<Department> listDepartments() {
        List<Department> all = departments.findAll();
        List<Teacher> teachers = allTeachers();
        for (Department department : all) {
            // OOP[Composition and Aggregation]: a department holds references to teachers that exist on their own
            teachers.stream().filter(t -> department.getCode().equals(t.getDepartmentCode()))
                    .forEach(department::addTeacher);
        }
        return all;
    }

    /**
     * Creates a department (administrators only).
     *
     * @param actor the signed-in administrator
     * @param code  short code
     * @param name  full name
     * @return the saved department
     */
    public Department createDepartment(User actor, String code, String name) {
        Guard.admin(actor);
        ensureCodeFree(code, 0L);
        return departments.save(new Department(Validator.requireText("code", code, 10).toUpperCase(),
                Validator.requireText("name", name, 80)));
    }

    /**
     * Renames a department (administrators only).
     *
     * @param actor the signed-in administrator
     * @param id    the department
     * @param code  new short code
     * @param name  new name
     * @return the saved department
     */
    public Department updateDepartment(User actor, long id, String code, String name) {
        Guard.admin(actor);
        Department department = requireDepartment(id);
        ensureCodeFree(code, id);
        department.setCode(Validator.requireText("code", code, 10).toUpperCase());
        department.setName(Validator.requireText("name", name, 80));
        return departments.save(department);
    }

    /**
     * Deletes a department that has no teachers (administrators only).
     *
     * @param actor the signed-in administrator
     * @param id    the department
     */
    public void deleteDepartment(User actor, long id) {
        Guard.admin(actor);
        Department department = requireDepartment(id);
        if (departments.countTeachers(department.getCode()) > 0) {
            throw new ConflictException("Move or remove the teachers of this department first.");
        }
        departments.deleteById(id);
    }

    /**
     * Adds a course to a department (administrators only).
     *
     * @param actor        the signed-in administrator
     * @param departmentId the department
     * @param code         course code
     * @param title        course title
     * @param creditHours  credit hours, 1 to 6
     * @return the saved course
     */
    public Course addCourse(User actor, long departmentId, String code, String title, int creditHours) {
        Guard.admin(actor);
        requireDepartment(departmentId);
        Course course = new Course(0L, Validator.requireText("code", code, 20).toUpperCase(),
                Validator.requireText("title", title, 100), Validator.range("creditHours", creditHours, 1, 6));
        return departments.saveCourse(departmentId, course);
    }

    /**
     * Removes a course (administrators only).
     *
     * @param actor    the signed-in administrator
     * @param courseId the course
     */
    public void deleteCourse(User actor, long courseId) {
        Guard.admin(actor);
        if (!departments.deleteCourse(courseId)) {
            throw NotFoundException.of("Course", courseId);
        }
    }

    /**
     * Marks a teacher as head of their department, or removes the title (administrators only).
     * A department has at most one head, so a new head replaces the old one.
     *
     * @param actor     the signed-in administrator
     * @param teacherId the teacher
     * @param head      {@code true} to make the teacher head of department
     * @return the saved teacher
     */
    public Teacher setHeadOfDepartment(User actor, long teacherId, boolean head) {
        Guard.admin(actor);
        Teacher teacher = users.findById(teacherId).filter(Teacher.class::isInstance).map(Teacher.class::cast)
                .orElseThrow(() -> NotFoundException.of("Teacher", teacherId));
        if (head) {
            demoteCurrentHead(teacher);
            HeadOfDepartment promoted = new HeadOfDepartment(teacher);
            users.save(promoted);
            return promoted;
        }
        Teacher plain = new Teacher(teacher);
        users.save(plain);
        return plain;
    }

    private void demoteCurrentHead(Teacher newHead) {
        for (User user : users.findByRole(Role.TEACHER)) {
            if (user.isHeadOfDepartment() && user.getId() != newHead.getId()
                    && ((Teacher) user).getDepartmentCode().equals(newHead.getDepartmentCode())) {
                users.save(new Teacher((Teacher) user));
            }
        }
    }

    /**
     * Finds the code of a department by its id.
     *
     * @param id the department id
     * @return the department code, for example {@code CSE}
     */
    public String departmentCodeOf(long id) {
        return requireDepartment(id).getCode();
    }

    private void loadSchedule(Teacher teacher) {
        schedules.findByTeacher(teacher.getId()).forEach(teacher::addScheduleEntry);
    }

    private Department requireDepartment(long id) {
        return departments.findById(id).orElseThrow(() -> NotFoundException.of("Department", id));
    }

    private void ensureCodeFree(String code, long ownId) {
        departments.findByCode(code == null ? "" : code.trim()).filter(d -> d.getId() != ownId).ifPresent(d -> {
            throw new ConflictException("A department with this code already exists.");
        });
    }
}
