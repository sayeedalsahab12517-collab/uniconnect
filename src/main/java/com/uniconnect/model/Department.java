package com.uniconnect.model;

import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * An academic department. It aggregates teachers and courses, which also exist without it.
 */
public class Department implements Identifiable {

    private long id;
    private String code;
    private String name;
    // OOP[Composition and Aggregation]: aggregation - teachers and courses are added to, not owned by, the department
    private final List<Teacher> teachers = new ArrayList<>();
    private final List<Course> courses = new ArrayList<>();

    /**
     * Creates the placeholder "General" department.
     */
    // OOP[Constructors]: default (no-argument) constructor chaining to the full one
    public Department() {
        this(0L, "GEN", "General");
    }

    /**
     * Creates a department that has not been saved yet.
     *
     * @param code short code such as CSE
     * @param name full name
     */
    public Department(String code, String name) {
        this(0L, code, name);
    }

    /**
     * Creates a department.
     *
     * @param id   id, 0 when not saved yet
     * @param code short code such as CSE
     * @param name full name
     */
    public Department(long id, String code, String name) {
        this.id = id;
        setCode(code);
        setName(name);
    }

    @Override
    public long getId() {
        return id;
    }

    /**
     * Sets the id after saving.
     *
     * @param id the new id
     */
    public void setId(long id) {
        this.id = id;
    }

    /**
     * Returns the code.
     *
     * @return the code
     */
    public String getCode() {
        return code;
    }

    /**
     * Sets the code (upper-cased).
     *
     * @param code the new code
     */
    public final void setCode(String code) {
        this.code = Validator.requireText("code", code, 20).toUpperCase(Locale.ROOT);
    }

    /**
     * Returns the name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the name.
     *
     * @param name the new name
     */
    public final void setName(String name) {
        this.name = Validator.requireText("name", name, Constants.MAX_NAME_LENGTH);
    }

    /**
     * Adds a teacher to the department if not already present.
     *
     * @param teacher the teacher
     */
    public void addTeacher(Teacher teacher) {
        if (!teachers.contains(teacher)) {
            teachers.add(teacher);
        }
    }

    /**
     * Adds several courses at once.
     *
     * @param newCourses the courses
     */
    // OOP[Varargs and Switch Expressions]: varargs method taking any number of courses
    public void addCourses(Course... newCourses) {
        Collections.addAll(courses, newCourses);
    }

    /**
     * Returns the teachers.
     *
     * @return an unmodifiable view
     */
    public List<Teacher> getTeachers() {
        return Collections.unmodifiableList(teachers);
    }

    /**
     * Returns the courses.
     *
     * @return an unmodifiable view
     */
    public List<Course> getCourses() {
        return Collections.unmodifiableList(courses);
    }

    /**
     * Counts the teachers.
     *
     * @return the number of teachers
     */
    public int teacherCount() {
        return teachers.size();
    }

    /**
     * Finds the head of department among the teachers.
     *
     * @return the head, or empty when none is set
     */
    public Optional<HeadOfDepartment> findHead() {
        for (Teacher teacher : teachers) {
            // OOP[instanceof and Casting]: pattern matching narrows Teacher to HeadOfDepartment
            if (teacher instanceof HeadOfDepartment head) {
                return Optional.of(head);
            }
        }
        return Optional.empty();
    }

    /**
     * Builds one dashboard line per teacher.
     *
     * @return the summaries, each produced by the teacher's own class
     */
    public List<String> directoryLines() {
        List<String> lines = new ArrayList<>();
        // OOP[Runtime Polymorphism]: Teacher references hold Teacher and HeadOfDepartment objects, the overridden method of the real class runs
        for (Teacher teacher : teachers) {
            lines.add(teacher.getRoleLabel() + ": " + teacher.getDashboardSummary());
        }
        return lines;
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
