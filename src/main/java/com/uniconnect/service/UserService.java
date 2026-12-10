package com.uniconnect.service;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Role;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Administrator operations on user accounts and the teacher's own profile editing.
 */
public class UserService {
    private final UserRepository users;
    private final DepartmentRepository departments;

    /**
     * Creates the service.
     *
     * @param users       user storage
     * @param departments department storage
     */
    // OOP[SOLID]: DIP - depends on repository interfaces supplied by the caller
    public UserService(UserRepository users, DepartmentRepository departments) {
        this.users = users;
        this.departments = departments;
    }

    /**
     * Lists every user (administrators only).
     *
     * @param actor the signed-in user
     * @return all users ordered by name
     */
    public List<User> listUsers(User actor) {
        Guard.admin(actor);
        return users.findAll();
    }

    /**
     * Creates an account of any role (administrators only).
     *
     * @param actor    the signed-in administrator
     * @param role     the role of the new user
     * @param name     full name
     * @param email    e-mail address
     * @param password initial password
     * @param attrs    role specific values (studentId, department, semester, employeeId, designation, ...)
     * @return the saved user
     */
    public User createUser(User actor, Role role, String name, String email, String password,
                           Map<String, String> attrs) {
        Guard.admin(actor);
        String cleanEmail = Validator.email(email);
        ensureEmailFree(cleanEmail);
        requireDepartmentFor(role, attrs);
        User user = UserFactory.create(role, Validator.name(name), cleanEmail, password, attrs);
        return users.save(user);
    }

    /**
     * Activates or deactivates an account. Administrators cannot deactivate themselves.
     *
     * @param actor  the signed-in administrator
     * @param userId the target user
     * @param active the wanted state
     * @return the updated user
     */
    public User setActive(User actor, long userId, boolean active) {
        Guard.admin(actor);
        User target = require(userId);
        if (target.getId() == actor.getId() && !active) {
            throw new ConflictException("You cannot deactivate your own account.");
        }
        if (active) {
            target.activate();
        } else {
            target.deactivate();
        }
        return users.save(target);
    }

    /**
     * Changes the role of a user by rebuilding it as the matching subclass.
     *
     * @param actor   the signed-in administrator
     * @param userId  the target user
     * @param newRole the new role
     * @param attrs   extra values for the new role; missing values get safe defaults
     * @return the user in its new role
     */
    public User changeRole(User actor, long userId, Role newRole, Map<String, String> attrs) {
        Guard.admin(actor);
        User target = require(userId);
        if (target.getId() == actor.getId()) {
            throw new ConflictException("You cannot change your own role.");
        }
        if (target.getRole() == newRole) {
            return target;
        }
        Map<String, String> values = withDefaults(target, newRole, attrs);
        requireDepartmentFor(newRole, values);
        User converted = UserFactory.restore(target.getId(), newRole, target.getName(), target.getEmail(),
                target.getPasswordHash(), values);
        if (!target.isActive()) {
            converted.deactivate();
        }
        return users.save(converted);
    }

    /**
     * Lets a teacher edit their own profile.
     *
     * @param actor       the signed-in teacher
     * @param designation job title
     * @param office      room or office
     * @param bio         short biography
     * @return the updated teacher
     */
    public Teacher updateTeacherProfile(User actor, String designation, String office, String bio) {
        Teacher teacher = Guard.teacher(actor);
        teacher.setDesignation(Validator.requireText("designation", designation, Constants.MAX_NAME_LENGTH));
        teacher.setOffice(Validator.optionalText("office", office, Constants.MAX_NAME_LENGTH));
        teacher.setBio(Validator.optionalText("bio", bio, Constants.MAX_LONG_TEXT_LENGTH));
        users.save(teacher);
        return teacher;
    }

    /**
     * Loads a user or fails.
     *
     * @param id the user id
     * @return the user
     */
    public User require(long id) {
        return users.findById(id).orElseThrow(() -> NotFoundException.of("User", id));
    }

    private void ensureEmailFree(String email) {
        if (users.findByEmail(email).isPresent()) {
            throw ValidationException.forField("email", "An account with this e-mail already exists.");
        }
    }

    private void requireDepartmentFor(Role role, Map<String, String> attrs) {
        if (role == Role.ADMIN) {
            return;
        }
        String code = attrs == null ? null : attrs.get("department");
        if (code == null || departments.findByCode(code.trim()).isEmpty()) {
            throw ValidationException.forField("department", "Choose an existing department.");
        }
        attrs.put("department", code.trim().toUpperCase());
    }

    private static Map<String, String> withDefaults(User target, Role newRole, Map<String, String> attrs) {
        Map<String, String> values = new HashMap<>(attrs == null ? Map.of() : attrs);
        // OOP[instanceof and Casting]: keep the department of the old role when the admin does not name one
        if (!values.containsKey("department")) {
            if (target instanceof Teacher teacher) {
                values.put("department", teacher.getDepartmentCode());
            } else if (target instanceof Student student) {
                values.put("department", student.getDepartmentCode());
            }
        }
        // OOP[Varargs and Switch Expressions]: switch statement supplying defaults per role
        switch (newRole) {
            case STUDENT -> {
                values.putIfAbsent("studentId", "STU-" + target.getId());
                values.putIfAbsent("semester", "1");
            }
            case TEACHER -> {
                values.putIfAbsent("employeeId", "EMP-" + target.getId());
                values.putIfAbsent("designation", "Lecturer");
            }
            case ADMIN -> values.clear();
        }
        return values;
    }
}
