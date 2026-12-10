package com.uniconnect.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thrown when user input is invalid. May carry one message per input field.
 */
// OOP[Inheritance]: unchecked exception inheriting the code handling of UniConnectException
public class ValidationException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    /** Generic message used when several fields are wrong. */
    public static final String DEFAULT_MESSAGE = "Please fix the highlighted fields.";

    private final LinkedHashMap<String, String> fieldErrors = new LinkedHashMap<>();

    /**
     * Creates an exception without field details.
     *
     * @param message the message
     */
    public ValidationException(String message) {
        // OOP[Constructors]: this(...) chaining to the full constructor
        this(message, Collections.emptyMap());
    }

    /**
     * Creates an exception with a message per field.
     *
     * @param message     the general message
     * @param fieldErrors field name to message
     */
    public ValidationException(String message, Map<String, String> fieldErrors) {
        super("VALIDATION", message);
        this.fieldErrors.putAll(fieldErrors);
    }

    /**
     * Creates an exception for one invalid field.
     *
     * @param field   the field name
     * @param message why the value is wrong
     * @return the new exception
     */
    // OOP[Static Members]: static factory method that needs no instance
    public static ValidationException forField(String field, String message) {
        return new ValidationException(message, Map.of(field, message));
    }

    /**
     * Returns the per-field messages.
     *
     * @return an unmodifiable map, possibly empty
     */
    public Map<String, String> getFieldErrors() {
        return Collections.unmodifiableMap(fieldErrors);
    }
}
