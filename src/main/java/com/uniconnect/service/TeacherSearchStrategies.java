package com.uniconnect.service;

import com.uniconnect.interfaces.Searchable;
import com.uniconnect.interfaces.SearchStrategy;
import com.uniconnect.model.Teacher;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Searches a collection of teachers. The matching rules are {@link SearchStrategy} lambdas; the three
 * {@code searchTeachers} overloads combine them.
 */
public class TeacherSearchStrategies implements Searchable<Teacher> {

    private final Collection<Teacher> teachers;

    /**
     * Creates a search over a collection of teachers.
     *
     * @param teachers the teachers to search (copied)
     */
    public TeacherSearchStrategies(Collection<Teacher> teachers) {
        this.teachers = new ArrayList<>(teachers);
    }

    /**
     * Rule: the name contains a text (case-insensitive); a blank text matches everyone.
     *
     * @param text the text
     * @return the rule
     */
    // OOP[Lambdas and Streams]: strategies written as lambda expressions
    // OOP[Design Patterns]: Strategy pattern - interchangeable matching rules
    public static SearchStrategy<Teacher> byName(String text) {
        String needle = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return teacher -> teacher.getName().toLowerCase(Locale.ROOT).contains(needle);
    }

    /**
     * Rule: the teacher belongs to a department code; a blank code matches everyone.
     *
     * @param code the department code
     * @return the rule
     */
    public static SearchStrategy<Teacher> byDepartment(String code) {
        boolean any = code == null || code.isBlank();
        return teacher -> any || teacher.getDepartmentCode().equalsIgnoreCase(code.trim());
    }

    /**
     * Rule: the teacher has a free consultation slot on a weekday that does not clash with a class.
     *
     * @param day the weekday
     * @return the rule
     */
    public static SearchStrategy<Teacher> availableOn(DayOfWeek day) {
        return teacher -> teacher.hasClassFreeSlotOn(day);
    }

    /**
     * Finds teachers by name.
     *
     * @param name part of the name
     * @return matches sorted by name
     */
    // OOP[Polymorphism-Overloading]: three searchTeachers methods with different parameter lists
    public List<Teacher> searchTeachers(String name) {
        return run(byName(name));
    }

    /**
     * Finds teachers by name and department.
     *
     * @param name       part of the name
     * @param department department code
     * @return matches sorted by name
     */
    public List<Teacher> searchTeachers(String name, String department) {
        return run(byName(name).and(byDepartment(department)));
    }

    /**
     * Finds teachers by name and department who have a free slot on a weekday.
     *
     * @param name       part of the name
     * @param department department code
     * @param day        the weekday, null means any day
     * @return matches sorted by name
     */
    public List<Teacher> searchTeachers(String name, String department, DayOfWeek day) {
        SearchStrategy<Teacher> rule = byName(name).and(byDepartment(department));
        return run(day == null ? rule : rule.and(availableOn(day)));
    }

    @Override
    public List<Teacher> search(String query) {
        return searchTeachers(query);
    }

    private List<Teacher> run(SearchStrategy<Teacher> rule) {
        return teachers.stream().filter(rule::matches).sorted(Teacher.BY_NAME).collect(Collectors.toList());
    }
}
