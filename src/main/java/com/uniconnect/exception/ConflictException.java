package com.uniconnect.exception;

/**
 * Thrown when an action clashes with existing data, for example a duplicate e-mail address.
 */
public class ConflictException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what clashes
     */
    public ConflictException(String message) {
        super("CONFLICT", message);
    }
}
