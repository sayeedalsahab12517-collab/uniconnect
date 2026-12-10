package com.uniconnect.service;

import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.model.Audience;
import com.uniconnect.model.Course;
import com.uniconnect.model.Department;
import com.uniconnect.model.MessageThread;
import com.uniconnect.model.Role;
import com.uniconnect.model.Schedule;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.ScheduleRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.DateTimeUtil;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fills an empty database with demo departments, people, slots, notices and appointments.
 * Slots are generated relative to today, so the demo never goes stale.
 */
public class DemoDataSeeder {
    /** Password of every demo account. Change it (or hide the hint) before real use. */
    public static final String DEMO_PASSWORD = "Demo@1234";

    private static final String[][] TEACHERS = {
        {"Dr. Nasrin Akter", "Professor", "CSE", "Room 405", "true",
            "Teaches object-oriented programming and software design. Head of the CSE department."},
        {"Mr. Rafiq Hasan", "Assistant Professor", "CSE", "Room 410", "false",
            "Interested in databases and web systems."},
        {"Ms. Tahmina Sultana", "Lecturer", "CSE", "Room 412", "false",
            "Teaches algorithms and supervises student projects."},
        {"Dr. Imran Hossain", "Professor", "EEE", "Room 305", "true",
            "Works on power systems. Head of the EEE department."},
        {"Ms. Farzana Karim", "Associate Professor", "EEE", "Room 308", "false",
            "Teaches digital signal processing and communication."},
        {"Mr. Kamal Uddin", "Lecturer", "EEE", "Room 311", "false",
            "Teaches circuits and electronics laboratories."}
    };
    private static final String[][] STUDENTS = {
        {"Ayesha Rahman", "CSE", "3"}, {"Tanvir Ahmed", "CSE", "5"}, {"Mim Chowdhury", "CSE", "2"},
        {"Sabbir Khan", "EEE", "4"}, {"Nusrat Jahan", "EEE", "6"}
    };

    private final UserRepository users;
    private final DepartmentRepository departments;
    private final TimeSlotRepository slots;
    private final ScheduleRepository schedules;
    private final AppointmentService appointmentService;
    private final AnnouncementService announcementService;
    private final MessageService messageService;
    private final Clock clock;

    /**
     * Creates the seeder.
     *
     * @param users               user storage
     * @param departments         department storage
     * @param slots               slot storage
     * @param schedules           class schedule storage
     * @param appointmentService  used to create the demo appointments through the real rules
     * @param announcementService used to post the demo announcements
     * @param messageService      used to create a demo inquiry
     * @param clock               the time source
     */
    public DemoDataSeeder(UserRepository users, DepartmentRepository departments, TimeSlotRepository slots,
                          ScheduleRepository schedules, AppointmentService appointmentService,
                          AnnouncementService announcementService, MessageService messageService, Clock clock) {
        this.users = users;
        this.departments = departments;
        this.slots = slots;
        this.schedules = schedules;
        this.appointmentService = appointmentService;
        this.announcementService = announcementService;
        this.messageService = messageService;
        this.clock = clock;
    }

    /**
     * One demo login shown on the login page and in the README.
     *
     * @param role     the role
     * @param email    the e-mail address
     * @param password the password
     */
    public record DemoAccount(String role, String email, String password) {
    }

    /**
     * Lists one demo login per role.
     *
     * @return the accounts
     */
    public static List<DemoAccount> demoAccounts() {
        return List.of(new DemoAccount("STUDENT", "student1@uniconnect.edu", DEMO_PASSWORD),
                new DemoAccount("TEACHER", "teacher1@uniconnect.edu", DEMO_PASSWORD),
                new DemoAccount("ADMIN", "admin@uniconnect.edu", DEMO_PASSWORD));
    }

    /** Creates all demo data. */
    public void seed() {
        seedDepartments();
        User admin = users.save(UserFactory.create(Role.ADMIN, "University Administrator", "admin@uniconnect.edu",
                DEMO_PASSWORD, Map.of()));
        List<Teacher> teachers = seedTeachers();
        List<User> students = seedStudents();
        teachers.forEach(this::seedSchedule);
        teachers.forEach(this::seedSlots);
        seedAnnouncements(admin, teachers.get(0));
        seedAppointments(teachers, students);
        seedInquiry(students.get(0), teachers.get(0));
    }

    private void seedDepartments() {
        Department cse = departments.save(new Department("CSE", "Computer Science & Engineering"));
        departments.saveCourse(cse.getId(), new Course(0L, "CSE201", "Object-Oriented Programming", 3));
        departments.saveCourse(cse.getId(), new Course(0L, "CSE301", "Database Systems", 3));
        departments.saveCourse(cse.getId(), new Course(0L, "CSE305", "Software Engineering", 3));
        Department eee = departments.save(new Department("EEE", "Electrical & Electronic Engineering"));
        departments.saveCourse(eee.getId(), new Course(0L, "EEE201", "Circuits and Systems", 3));
        departments.saveCourse(eee.getId(), new Course(0L, "EEE305", "Digital Signal Processing", 3));
    }

    private List<Teacher> seedTeachers() {
        List<Teacher> saved = new ArrayList<>();
        for (int i = 0; i < TEACHERS.length; i++) {
            String[] row = TEACHERS[i];
            Map<String, String> attrs = new HashMap<>();
            attrs.put("employeeId", "EMP-" + (1001 + i));
            attrs.put("designation", row[1]);
            attrs.put("department", row[2]);
            attrs.put("office", row[3]);
            attrs.put("headOfDepartment", row[4]);
            attrs.put("bio", row[5]);
            User teacher = UserFactory.create(Role.TEACHER, row[0], "teacher" + (i + 1) + "@uniconnect.edu",
                    DEMO_PASSWORD, attrs);
            saved.add((Teacher) users.save(teacher));
        }
        return saved;
    }

    private List<User> seedStudents() {
        List<User> saved = new ArrayList<>();
        for (int i = 0; i < STUDENTS.length; i++) {
            Map<String, String> attrs = new HashMap<>();
            attrs.put("studentId", "252-15-" + (101 + i));
            attrs.put("department", STUDENTS[i][1]);
            attrs.put("semester", STUDENTS[i][2]);
            saved.add(users.save(UserFactory.create(Role.STUDENT, STUDENTS[i][0],
                    "student" + (i + 1) + "@uniconnect.edu", DEMO_PASSWORD, attrs)));
        }
        return saved;
    }

    private void seedSchedule(Teacher teacher) {
        boolean cse = "CSE".equals(teacher.getDepartmentCode());
        String course = cse ? "CSE201" : "EEE201";
        schedules.save(new Schedule(0L, teacher.getId(), DayOfWeek.SUNDAY, LocalTime.of(9, 0), LocalTime.of(10, 30),
                course, cse ? "B-302" : "C-105"));
        schedules.save(new Schedule(0L, teacher.getId(), DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(10, 30),
                course, cse ? "B-302" : "C-105"));
        schedules.save(new Schedule(0L, teacher.getId(), DayOfWeek.WEDNESDAY, LocalTime.of(13, 0),
                LocalTime.of(14, 30), cse ? "CSE301" : "EEE305", cse ? "Lab-2" : "Lab-4"));
    }

    private void seedSlots(Teacher teacher) {
        LocalDate today = DateTimeUtil.today(clock);
        int morning = 10 + (int) (teacher.getId() % 2);
        for (int offset = 0; offset < 14; offset++) {
            LocalDate date = today.plusDays(offset);
            if (date.getDayOfWeek() == DayOfWeek.FRIDAY || date.getDayOfWeek() == DayOfWeek.SATURDAY) {
                continue;
            }
            addSlotIfFuture(teacher, date, LocalTime.of(morning, 0), LocalTime.of(morning, 30));
            addSlotIfFuture(teacher, date, LocalTime.of(morning, 30), LocalTime.of(morning + 1, 0));
            addSlotIfFuture(teacher, date, LocalTime.of(15, 0), LocalTime.of(15, 30));
        }
    }

    private void addSlotIfFuture(Teacher teacher, LocalDate date, LocalTime start, LocalTime end) {
        TimeSlot slot = new TimeSlot(0L, teacher.getId(), date, start, end);
        if (!slot.isInPast(clock)) {
            slots.save(slot);
        }
    }

    private void seedAnnouncements(User admin, Teacher head) {
        announcementService.post(admin, "Final examination schedule published",
                "The final examination routine is now available. Please check your exam dates and rooms.",
                Audience.ALL, null, true);
        announcementService.post(admin, "Programming contest registration is open",
                "Teams of three can register until the end of next week. Ask your faculty advisor for details.",
                Audience.STUDENTS, null, false);
        announcementService.post(admin, "Faculty meeting on Thursday",
                "All teachers are invited to the academic council meeting at 3 pm in the seminar hall.",
                Audience.TEACHERS, null, false);
        announcementService.post(head, "OOP lab moved to room B-302",
                "From next week the Object-Oriented Programming lab takes place in room B-302.",
                Audience.DEPARTMENT, null, false);
    }

    private void seedAppointments(List<Teacher> teachers, List<User> students) {
        try {
            appointmentService.book(students.get(0), futureSlot(teachers.get(0), 0).getId(), "Project supervision");
            long approved = appointmentService.book(students.get(1), futureSlot(teachers.get(0), 3).getId(),
                    "Help with the lab report").getId();
            appointmentService.approve(teachers.get(0), approved);
            long rejected = appointmentService.book(students.get(2), futureSlot(teachers.get(1), 0).getId(),
                    "Grade review").getId();
            appointmentService.reject(teachers.get(1), rejected, "Please bring your answer sheet to my office hour.");
            long proposed = appointmentService.book(students.get(0), futureSlot(teachers.get(2), 1).getId(),
                    "Thesis topic discussion").getId();
            appointmentService.propose(teachers.get(2), proposed, futureSlot(teachers.get(2), 4).getId(),
                    "I am in class at that time. Would this slot work?");
            long cancelled = appointmentService.book(students.get(3), futureSlot(teachers.get(3), 2).getId(),
                    "Advice on course selection").getId();
            appointmentService.cancel(students.get(3), cancelled);
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException("Fresh demo slots cannot already be booked", e);
        }
    }

    private void seedInquiry(User student, Teacher teacher) {
        MessageThread thread = messageService.startThread(student, teacher.getId(), "Question about the OOP lab report",
                "Should the report include the UML class diagram or only the source code?");
        messageService.reply(teacher, thread.getId(), "Please include both. The diagram counts for five marks.");
    }

    private TimeSlot futureSlot(Teacher teacher, int index) {
        List<TimeSlot> future = new ArrayList<>();
        for (TimeSlot slot : slots.findByTeacher(teacher.getId())) {
            if (!slot.isInPast(clock) && slot.getDate().isAfter(DateTimeUtil.today(clock))) {
                future.add(slot);
            }
        }
        return future.get(index * 3 % future.size());
    }
}
