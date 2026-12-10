package com.uniconnect.exception;

/**
 * Base class of every unchecked business exception in UniConnect.
 * It carries a short machine-readable error code that the web layer maps to an HTTP status.
 */
// OOP[Abstraction]: abstract exception base class that cannot be thrown directly
public abstract class UniConnectException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String code;

    /**
     * Creates the exception.
     *
     * @param code    machine-readable error code such as {@code NOT_FOUND}
     * @param message human-readable message that is safe to show to users
     */
    // OOP[Constructors]: parameterized constructor that forwards to super(...)
    protected UniConnectException(String code, String message) {
        // OOP[this and super]: super(...) passes the message up to RuntimeException
        super(message);
        this.code = code;
    }

    /**
     * Returns the machine-readable error code.
     *
     * @return the error code
     */
    public final String getCode() {
        return code;
    }
}
