package com.uniconnect.model;

import java.util.Set;

/**
 * Life-cycle states of an appointment and the transitions between them.
 */
// OOP[Enums]: enum with a label field, a constructor and behaviour methods that define the allowed status transitions
public enum AppointmentStatus {
    /** Waiting for the teacher. */
    PENDING("Pending"),
    /** Accepted by the teacher. */
    APPROVED("Approved"),
    /** Declined by the teacher. */
    REJECTED("Rejected"),
    /** The teacher suggested another time. */
    RESCHEDULE_PROPOSED("Reschedule proposed"),
    /** Cancelled by the student. */
    CANCELLED("Cancelled"),
    /** The meeting took place. */
    COMPLETED("Completed");

    private final String label;

    AppointmentStatus(String label) {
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
     * Lists the statuses that may follow this one.
     *
     * @return the allowed next statuses
     */
    // OOP[Varargs and Switch Expressions]: switch expression returning the allowed next states
    public Set<AppointmentStatus> allowedNext() {
        return switch (this) {
            case PENDING -> Set.of(APPROVED, REJECTED, RESCHEDULE_PROPOSED, CANCELLED);
            case APPROVED -> Set.of(CANCELLED, COMPLETED);
            case RESCHEDULE_PROPOSED -> Set.of(APPROVED, CANCELLED);
            case REJECTED, CANCELLED, COMPLETED -> Set.of();
        };
    }

    /**
     * Tells whether a change to another status is allowed.
     *
     * @param next the wanted status
     * @return {@code true} when allowed
     */
    public boolean canTransitionTo(AppointmentStatus next) {
        return allowedNext().contains(next);
    }

    /**
     * Tells whether no further change is possible.
     *
     * @return {@code true} for REJECTED, CANCELLED and COMPLETED
     */
    public boolean isFinal() {
        return allowedNext().isEmpty();
    }

    /**
     * Tells whether the appointment counts towards a student's daily limit (pending or approved).
     *
     * @return {@code true} for PENDING and APPROVED
     */
    public boolean isActive() {
        return this == PENDING || this == APPROVED;
    }
}
