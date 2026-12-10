package com.uniconnect.exception;

/**
 * Thrown when a signed-in user tries something their role or ownership does not allow.
 */
public class UnauthorizedActionException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what was not allowed
     */
    public UnauthorizedActionException(String message) {
        super("FORBIDDEN", message);
    }
}
