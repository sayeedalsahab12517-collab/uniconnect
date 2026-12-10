package com.uniconnect.model;

import com.uniconnect.exception.ValidationException;
import java.util.Locale;

/**
 * The account roles of UniConnect.
 */
// OOP[Enums]: enum with a field, a constructor and methods
public enum Role {
    /** A student. */
    STUDENT("Student"),
    /** A teacher. */
    TEACHER("Teacher"),
    /** An administrator. */
    ADMIN("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    /**
     * Returns the text shown to users.
     *
     * @return the label
     */
    public String getLabel() {
        return label;
    }

    /**
     * Converts text such as "teacher" to a role.
     *
     * @param text the text
     * @return the role
     */
    public static Role fromString(String text) {
        if (text == null) {
            throw ValidationException.forField("role", "Role is required.");
        }
        try {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ValidationException.forField("role", "Role must be STUDENT, TEACHER or ADMIN.");
        }
    }
}
