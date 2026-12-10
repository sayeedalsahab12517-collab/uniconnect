package com.uniconnect.model;

/**
 * Category of a notification.
 */
public enum NotificationKind {
    /** About an appointment. */
    APPOINTMENT("Appointment"),
    /** About an announcement. */
    ANNOUNCEMENT("Announcement"),
    /** A system message. */
    SYSTEM("System");

    private final String label;

    NotificationKind(String label) {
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
}
