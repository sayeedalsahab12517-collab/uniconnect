package com.uniconnect.exception;

/**
 * Checked exception thrown when someone tries to book a slot that is no longer available.
 */
// OOP[Exception Handling]: custom CHECKED exception, callers must catch or declare it
public class SlotAlreadyBookedException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Error code used by the web layer. */
    public static final String CODE = "SLOT_TAKEN";

    private final long slotId;

    /**
     * Creates the exception.
     *
     * @param slotId id of the slot that could not be booked
     */
    public SlotAlreadyBookedException(long slotId) {
        super("This time slot has already been booked.");
        this.slotId = slotId;
    }

    /**
     * Returns the id of the slot that was already taken.
     *
     * @return the slot id
     */
    public long getSlotId() {
        return slotId;
    }

    /**
     * Returns the error code used in API responses.
     *
     * @return {@link #CODE}
     */
    public String getCode() {
        return CODE;
    }
}
