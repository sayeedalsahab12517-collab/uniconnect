package com.uniconnect.exception;

/**
 * Thrown when the storage layer fails unexpectedly. The message is generic; the cause keeps the details.
 */
public final class DataAccessException extends UniConnectException {
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param cause the underlying storage error
     */
    public DataAccessException(Throwable cause) {
        super("SERVER_ERROR", "A storage error occurred.");
        initCause(cause);
    }
}
