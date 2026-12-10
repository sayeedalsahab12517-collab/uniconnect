package com.uniconnect.model;

/**
 * State of a consultation slot.
 */
public enum SlotStatus {
    /** Free to book. */
    AVAILABLE("Available"),
    /** Taken by an approved appointment. */
    BOOKED("Booked"),
    /** Blocked by the teacher. */
    BLOCKED("Blocked");

    private final String label;

    SlotStatus(String label) {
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
