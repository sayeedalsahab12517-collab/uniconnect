package com.uniconnect.model;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * A teacher account. A teacher owns (composition) a list of consultation slots and class schedule entries.
 */
public class Teacher extends User {

    /** Orders teachers alphabetically by name. */
    // OOP[Nested Classes]: anonymous class implementing Comparator
    // OOP[Comparable and Comparator]: Comparator constant sorting teachers by name
    public static final Comparator<Teacher> BY_NAME = new Comparator<>() {
        @Override
        public int compare(Teacher a, Teacher b) {
            return a.getName().compareToIgnoreCase(b.getName());
        }
    };

    /** Orders teachers by department code, then by name. */
    public static final Comparator<Teacher> BY_DEPARTMENT =
            Comparator.comparing(Teacher::getDepartmentCode).thenComparing(BY_NAME);

    private String employeeId;
    private String designation;
    private String departmentCode;
    private String office;
    private String bio;
    // OOP[Composition and Aggregation]: composition - the teacher's slots and schedule entries belong to the teacher
    private final List<TimeSlot> slots = new ArrayList<>();
    private final List<Schedule> schedule = new ArrayList<>();

    /**
     * Creates a teacher with an empty office and biography.
     *
     * @param id             id, 0 when not saved yet
     * @param name           full name
     * @param email          e-mail address
     * @param passwordHash   stored password hash
     * @param employeeId     employee number
     * @param designation    job title
     * @param departmentCode department code
     */
    public Teacher(long id, String name, String email, String passwordHash,
                   String employeeId, String designation, String departmentCode) {
        this(id, name, email, passwordHash, employeeId, designation, departmentCode, "", "");
    }

    /**
     * Creates a teacher with all profile data.
     *
     * @param id             id, 0 when not saved yet
     * @param name           full name
     * @param email          e-mail address
     * @param passwordHash   stored password hash
     * @param employeeId     employee number
     * @param designation    job title
     * @param departmentCode department code
     * @param office         office or room
     * @param bio            short biography
     */
    public Teacher(long id, String name, String email, String passwordHash, String employeeId,
                   String designation, String departmentCode, String office, String bio) {
        super(id, name, email, passwordHash, Role.TEACHER);
        setEmployeeId(employeeId);
        setDesignation(designation);
        setDepartmentCode(departmentCode);
        setOffice(office);
        setBio(bio);
    }

    /**
     * Copy constructor: copies the profile and makes deep copies of all slots and schedule entries.
     *
     * @param other the teacher to copy
     */
    public Teacher(Teacher other) {
        super(other);
        this.employeeId = other.employeeId;
        this.designation = other.designation;
        this.departmentCode = other.departmentCode;
        this.office = other.office;
        this.bio = other.bio;
        for (TimeSlot slot : other.slots) {
            this.slots.add(slot.clone());
        }
        this.schedule.addAll(other.schedule);
    }

    /**
     * Returns the employee number.
     *
     * @return the employee id
     */
    public String getEmployeeId() {
        return employeeId;
    }

    /**
     * Sets the employee number.
     *
     * @param employeeId the new number
     */
    public final void setEmployeeId(String employeeId) {
        this.employeeId = Validator.requireText("employeeId", employeeId, 30);
    }

    /**
     * Returns the job title.
     *
     * @return the designation
     */
    public String getDesignation() {
        return designation;
    }

    /**
     * Sets the job title.
     *
     * @param designation the new title
     */
    public final void setDesignation(String designation) {
        this.designation = Validator.requireText("designation", designation, Constants.MAX_NAME_LENGTH);
    }

    /**
     * Returns the department code.
     *
     * @return the code
     */
    public String getDepartmentCode() {
        return departmentCode;
    }

    /**
     * Sets the department code.
     *
     * @param departmentCode the new code
     */
    public final void setDepartmentCode(String departmentCode) {
        this.departmentCode = Validator.requireText("department", departmentCode, 20);
    }

    /**
     * Returns the office or room.
     *
     * @return the office, empty when unknown
     */
    public String getOffice() {
        return office;
    }

    /**
     * Sets the office or room.
     *
     * @param office the new office, may be empty
     */
    public final void setOffice(String office) {
        this.office = Validator.optionalText("office", office, Constants.MAX_NAME_LENGTH);
    }

    /**
     * Returns the biography.
     *
     * @return the bio, empty when unknown
     */
    public String getBio() {
        return bio;
    }

    /**
     * Sets the biography.
     *
     * @param bio the new text, may be empty
     */
    public final void setBio(String bio) {
        this.bio = Validator.optionalText("bio", bio, Constants.MAX_LONG_TEXT_LENGTH);
    }

    /**
     * Returns all consultation slots.
     *
     * @return an unmodifiable view
     */
    public List<TimeSlot> getSlots() {
        return Collections.unmodifiableList(slots);
    }

    /**
     * Returns the class timetable.
     *
     * @return an unmodifiable view
     */
    public List<Schedule> getSchedule() {
        return Collections.unmodifiableList(schedule);
    }

    /**
     * Adds a consultation slot that must not overlap an existing one.
     *
     * @param slot the slot
     */
    public void addSlot(TimeSlot slot) {
        for (TimeSlot existing : slots) {
            if (existing.overlaps(slot)) {
                throw new ConflictException("This slot overlaps another slot of the same teacher.");
            }
        }
        slots.add(slot);
    }

    /**
     * Removes a slot by id.
     *
     * @param slotId the slot id
     * @return {@code true} when a slot was removed
     */
    public boolean removeSlot(long slotId) {
        return slots.removeIf(slot -> slot.getId() == slotId);
    }

    /**
     * Adds a class to the timetable; it must not overlap another class on the same day.
     *
     * @param entry the timetable entry
     */
    public void addScheduleEntry(Schedule entry) {
        for (Schedule existing : schedule) {
            if (existing.getDayOfWeek() == entry.getDayOfWeek()
                    && existing.getTimeRange().overlaps(entry.getTimeRange())) {
                throw new ConflictException("This class overlaps another class on the same day.");
            }
        }
        schedule.add(entry);
    }

    /**
     * Removes a timetable entry by id.
     *
     * @param entryId the entry id
     * @return {@code true} when an entry was removed
     */
    public boolean removeScheduleEntry(long entryId) {
        return schedule.removeIf(entry -> entry.getId() == entryId);
    }

    /**
     * Returns the bookable slots in time order.
     *
     * @return the available slots
     */
    // OOP[Lambdas and Streams]: Stream pipeline with filter and sorted, using method references
    public List<TimeSlot> availableSlots() {
        return slots.stream().filter(TimeSlot::isBookable).sorted().collect(Collectors.toList());
    }

    /**
     * Counts the bookable slots.
     *
     * @return the number of open slots
     */
    public int openSlotCount() {
        return (int) slots.stream().filter(TimeSlot::isBookable).count();
    }

    /**
     * Groups all slots by date in date order.
     *
     * @return map from date to slots of that date
     */
    // OOP[Collections]: TreeMap keeps the dates sorted
    public Map<LocalDate, List<TimeSlot>> slotsByDate() {
        Map<LocalDate, List<TimeSlot>> byDate = new TreeMap<>();
        for (TimeSlot slot : slots) {
            byDate.computeIfAbsent(slot.getDate(), d -> new ArrayList<>()).add(slot);
        }
        return byDate;
    }

    /**
     * Tells whether the teacher has a bookable slot on a weekday that does not clash with a class.
     *
     * @param day the weekday
     * @return {@code true} when such a slot exists
     */
    public boolean hasClassFreeSlotOn(DayOfWeek day) {
        return slots.stream()
                .filter(TimeSlot::isBookable)
                .filter(slot -> slot.getDate().getDayOfWeek() == day)
                .anyMatch(slot -> schedule.stream()
                        .noneMatch(entry -> entry.getDayOfWeek() == day
                                && entry.getTimeRange().overlaps(slot.getTimeRange())));
    }

    // OOP[Polymorphism-Overriding]: Teacher overrides getRoleLabel() and getDashboardSummary() and HeadOfDepartment overrides them again
    @Override
    public String getRoleLabel() {
        return Role.TEACHER.getLabel();
    }

    @Override
    public String getDashboardSummary() {
        return greeting() + ", " + designation + ". You have " + openSlotCount()
                + " open consultation slots and " + schedule.size() + " weekly classes.";
    }
}
