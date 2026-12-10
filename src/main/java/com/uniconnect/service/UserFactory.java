package com.uniconnect.service;

import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Admin;
import com.uniconnect.model.HeadOfDepartment;
import com.uniconnect.model.Role;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.util.PasswordHasher;
import com.uniconnect.util.Validator;
import java.util.Map;

/**
 * Creates the right kind of {@link User} for a role.
 *
 * <p>Recognised attribute keys: {@code studentId}, {@code department}, {@code semester} (students);
 * {@code employeeId}, {@code designation}, {@code department}, {@code office}, {@code bio},
 * {@code headOfDepartment} (teachers).
 */
// OOP[Design Patterns]: Factory pattern - callers ask for a role and never choose the subclass themselves
public final class UserFactory {

    private UserFactory() {
    }

    /**
     * Creates a new, unsaved user (id 0) and hashes the clear-text password.
     *
     * @param role     the role
     * @param name     full name
     * @param email    e-mail address
     * @param password clear-text password
     * @param attrs    role specific attributes, may be null
     * @return the new user
     */
    public static User create(Role role, String name, String email, String password, Map<String, String> attrs) {
        Validator.password(password);
        return build(0L, role, name, email, PasswordHasher.hash(password), attrs == null ? Map.of() : attrs);
    }

    /**
     * Rebuilds a stored user from an existing hash (used by repositories).
     *
     * @param id           the stored id
     * @param role         the role
     * @param name         full name
     * @param email        e-mail address
     * @param passwordHash stored hash
     * @param attrs        role specific attributes
     * @return the user
     */
    public static User restore(long id, Role role, String name, String email, String passwordHash,
                               Map<String, String> attrs) {
        return build(id, role, name, email, passwordHash, attrs);
    }

    private static User build(long id, Role role, String name, String email, String hash,
                              Map<String, String> attrs) {
        // OOP[Runtime Polymorphism]: the factory returns the parent type User while the object is a Student, Teacher or Admin
        // OOP[Varargs and Switch Expressions]: switch expression choosing the subclass
        return switch (role) {
            case STUDENT -> buildStudent(id, name, email, hash, attrs);
            case TEACHER -> buildTeacher(id, name, email, hash, attrs);
            case ADMIN -> new Admin(id, name, email, hash);
        };
    }

    private static Student buildStudent(long id, String name, String email, String hash,
                                        Map<String, String> attrs) {
        Validator.requireAll("studentId", attrs.get("studentId"), "department", attrs.get("department"),
                "semester", attrs.get("semester"));
        int semester = parseSemester(attrs.get("semester"));
        return new Student(id, name, email, hash, attrs.get("studentId"), attrs.get("department"), semester);
    }

    private static Teacher buildTeacher(long id, String name, String email, String hash,
                                        Map<String, String> attrs) {
        Validator.requireAll("employeeId", attrs.get("employeeId"), "designation", attrs.get("designation"),
                "department", attrs.get("department"));
        String office = attrs.getOrDefault("office", "");
        String bio = attrs.getOrDefault("bio", "");
        if (Boolean.parseBoolean(attrs.get("headOfDepartment"))) {
            return new HeadOfDepartment(id, name, email, hash, attrs.get("employeeId"),
                    attrs.get("designation"), attrs.get("department"), office, bio);
        }
        return new Teacher(id, name, email, hash, attrs.get("employeeId"), attrs.get("designation"),
                attrs.get("department"), office, bio);
    }

    private static int parseSemester(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw ValidationException.forField("semester", "Semester must be a number.");
        }
    }
}
