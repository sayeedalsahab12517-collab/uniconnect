package com.uniconnect.exception;

import com.uniconnect.model.AppointmentStatus;

/**
 * Thrown when an appointment is moved to a status that its current status does not allow.
 */
public class IllegalStatusTransitionException extends UniConnectException {

    private static final long serialVersionUID = 1L;

    private final AppointmentStatus from;
    private final AppointmentStatus to;

    /**
     * Creates the exception.
     *
     * @param from current status
     * @param to   requested status
     */
    public IllegalStatusTransitionException(AppointmentStatus from, AppointmentStatus to) {
        super("ILLEGAL_TRANSITION",
                "An appointment that is " + from.getLabel() + " cannot become " + to.getLabel() + ".");
        this.from = from;
        this.to = to;
    }

    /**
     * Returns the status the appointment had.
     *
     * @return the current status
     */
    public AppointmentStatus getFrom() {
        return from;
    }

    /**
     * Returns the status that was requested.
     *
     * @return the requested status
     */
    public AppointmentStatus getTo() {
        return to;
    }
}
