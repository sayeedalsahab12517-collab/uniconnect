package com.uniconnect.exception;

/**
 * Thrown when a requested entity does not exist.
 */
public class NotFoundException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message what was not found
     */
    public NotFoundException(String message) {
        super("NOT_FOUND", message);
    }

    /**
     * Builds the exception for an entity id.
     *
     * @param entity entity name such as "Teacher"
     * @param id     the missing id
     * @return the new exception
     */
    public static NotFoundException of(String entity, long id) {
        return new NotFoundException(entity + " " + id + " was not found.");
    }
}
