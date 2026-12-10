package com.uniconnect.exception;

/**
 * Thrown when a login fails. The message is always the same so attackers learn nothing.
 */
public class InvalidLoginException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    /** The only message ever shown for a failed login. */
    public static final String GENERIC_MESSAGE = "Incorrect email or password.";

    /** Creates the exception with the generic message. */
    public InvalidLoginException() {
        super("INVALID_LOGIN", GENERIC_MESSAGE);
    }
}
