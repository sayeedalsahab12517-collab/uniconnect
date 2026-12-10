package com.uniconnect.exception;

/**
 * Thrown when too many failed logins were made in a short time.
 */
public class RateLimitedException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    private final long retryAfterSeconds;

    /**
     * Creates the exception.
     *
     * @param retryAfterSeconds seconds until another attempt is allowed
     */
    public RateLimitedException(long retryAfterSeconds) {
        super("RATE_LIMITED", "Too many failed attempts. Please try again later.");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /**
     * Returns how long the caller must wait.
     *
     * @return seconds to wait
     */
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
