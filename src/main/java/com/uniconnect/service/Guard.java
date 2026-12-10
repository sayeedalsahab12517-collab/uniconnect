package com.uniconnect.service;

import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.model.Admin;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;

/**
 * Small authorization helpers shared by the services. Every rule is enforced here, not in the web layer.
 */
final class Guard {

    private Guard() {
    }

    // OOP[Access Modifiers]: package-private - only the service package may use these helpers
    static Student student(User actor) {
        // OOP[instanceof and Casting]: pattern matching for instanceof checks the role and casts in one step
        if (actor instanceof Student student) {
            return student;
        }
        throw new UnauthorizedActionException("Only students can do this.");
    }

    static Teacher teacher(User actor) {
        if (actor instanceof Teacher teacher) {
            return teacher;
        }
        throw new UnauthorizedActionException("Only teachers can do this.");
    }

    static Admin admin(User actor) {
        if (actor instanceof Admin admin) {
            return admin;
        }
        throw new UnauthorizedActionException("Only administrators can do this.");
    }

    /**
     * Returns the department codes a user belongs to (none for administrators).
     *
     * @param user the user
     * @return an array usable as varargs for {@code Announcement.isVisibleTo}
     */
    static String[] departmentsOf(User user) {
        if (user instanceof Student student) {
            return new String[] {student.getDepartmentCode()};
        }
        if (user instanceof Teacher teacher) {
            return new String[] {teacher.getDepartmentCode()};
        }
        return new String[0];
    }
}
