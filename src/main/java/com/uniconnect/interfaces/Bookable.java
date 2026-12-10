package com.uniconnect.interfaces;

import com.uniconnect.exception.SlotAlreadyBookedException;

/**
 * Something that can be reserved by one person at a time.
 */
public interface Bookable {

    /**
     * Tells whether it can be booked right now.
     *
     * @return {@code true} when free
     */
    boolean isBookable();

    /**
     * Reserves it.
     *
     * @throws SlotAlreadyBookedException when it is not free
     */
    // OOP[Exception Handling]: throws clause declares the checked exception
    void markBooked() throws SlotAlreadyBookedException;

    /** Frees a reserved item again. */
    void release();

    /**
     * Describes the booking state in words.
     *
     * @return "free to book" or "not available"
     */
    default String bookingState() {
        // OOP[Varargs and Switch Expressions]: ternary operator choosing a text
        return isBookable() ? "free to book" : "not available";
    }
}
