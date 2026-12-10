package com.uniconnect.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Immutable record of something that happened to an appointment. Published to listeners (Observer pattern).
 */
public final class AppointmentEvent {

    /**
     * What happened.
     */
    // OOP[Nested Classes]: static nested enum, only meaningful together with AppointmentEvent
    public enum Type {
        /** A student requested an appointment. */
        REQUESTED,
        /** The teacher approved. */
        APPROVED,
        /** The teacher rejected. */
        REJECTED,
        /** The teacher proposed another time. */
        RESCHEDULE_PROPOSED,
        /** The student accepted the proposal. */
        PROPOSAL_ACCEPTED,
        /** The student declined the proposal. */
        PROPOSAL_DECLINED,
        /** The student cancelled. */
        CANCELLED,
        /** The appointment was completed. */
        COMPLETED
    }

    private final Type type;
    private final AppointmentSnapshot snapshot;
    private final long actorId;
    private final LocalDateTime occurredAt;

    /**
     * Creates an event.
     *
     * @param type       what happened
     * @param snapshot   the appointment after the change
     * @param actorId    id of the user who did it
     * @param occurredAt when it happened
     */
    public AppointmentEvent(Type type, AppointmentSnapshot snapshot, long actorId, LocalDateTime occurredAt) {
        this.type = Objects.requireNonNull(type, "type");
        this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
        this.actorId = actorId;
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }

    /**
     * Creates an event from a live appointment by taking its snapshot.
     *
     * @param type        what happened
     * @param appointment the appointment after the change
     * @param actorId     id of the user who did it
     * @param occurredAt  when it happened
     * @return the event
     */
    public static AppointmentEvent of(Type type, Appointment appointment, long actorId, LocalDateTime occurredAt) {
        return new AppointmentEvent(type, appointment.snapshot(), actorId, occurredAt);
    }

    /**
     * Returns what happened.
     *
     * @return the type
     */
    public Type getType() {
        return type;
    }

    /**
     * Returns the appointment state after the change.
     *
     * @return the snapshot
     */
    public AppointmentSnapshot getSnapshot() {
        return snapshot;
    }

    /**
     * Returns the id of the user who caused the event.
     *
     * @return the actor id
     */
    public long getActorId() {
        return actorId;
    }

    /**
     * Returns when it happened.
     *
     * @return the time
     */
    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    @Override
    public String toString() {
        return type + " " + snapshot;
    }
}
