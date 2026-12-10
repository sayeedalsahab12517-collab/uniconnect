package com.uniconnect.exception;

/**
 * Raised when a request needs a signed-in user but carries no valid session. Mapped to HTTP 401.
 */
public class UnauthenticatedException extends UniConnectException {
    private static final long serialVersionUID = 1L;

    /** Creates the exception with the standard message. */
    public UnauthenticatedException() {
        super("UNAUTHENTICATED", "Please sign in to continue.");
    }
}
