package com.uniconnect.model;

import java.util.Arrays;

/**
 * Who an announcement is meant for.
 */
public enum Audience {
    /** Everybody. */
    ALL("Everyone"),
    /** Students only. */
    STUDENTS("Students"),
    /** Teachers only. */
    TEACHERS("Teachers"),
    /** One department. */
    DEPARTMENT("Department");

    private final String label;

    Audience(String label) {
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
     * Tells whether a viewer should see an announcement of this audience.
     * Administrators see every announcement.
     *
     * @param viewerRole         role of the viewer
     * @param announcementDepartment department code of the announcement, may be null
     * @param viewerDepartments  department codes of the viewer (none for admins)
     * @return {@code true} when visible
     */
    public boolean appliesTo(Role viewerRole, String announcementDepartment, String... viewerDepartments) {
        if (viewerRole == Role.ADMIN) {
            return true;
        }
        return switch (this) {
            case ALL -> true;
            case STUDENTS -> viewerRole == Role.STUDENT;
            case TEACHERS -> viewerRole == Role.TEACHER;
            case DEPARTMENT -> announcementDepartment != null
                    && Arrays.asList(viewerDepartments).contains(announcementDepartment);
        };
    }
}
