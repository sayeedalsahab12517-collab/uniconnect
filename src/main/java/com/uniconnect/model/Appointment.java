package com.uniconnect.model;

import com.uniconnect.exception.IllegalStatusTransitionException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Objects;

/**
 * A request by a student to meet a teacher in a consultation slot. Its status can only change along
 * the transitions allowed by {@link AppointmentStatus}.
 */
// OOP[Classes and objects]: Appointment objects are created with new and combine state (status, slot) with behaviour (approve, cancel)
public class Appointment implements Identifiable, Comparable<Appointment> {

    /** Orders appointments by the start of their slot, earliest first. */
    // OOP[Comparable and Comparator]: static Comparator constants for ordering appointments
    public static final Comparator<Appointment> BY_SLOT_TIME = new BySlotTime();

    /** Orders appointments by creation time, newest first. */
    public static final Comparator<Appointment> NEWEST_FIRST = new NewestFirst();

    private long id;
    private final Student student;
    private final Teacher teacher;
    private TimeSlot slot;
    private TimeSlot proposedSlot;
    private String purpose;
    private AppointmentStatus status;
    private String teacherNote;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Creates a new PENDING appointment.
     *
     * @param id        id, 0 when not saved yet
     * @param student   the student
     * @param teacher   the teacher who owns the slot
     * @param slot      the booked slot
     * @param purpose   why the student wants to meet
     * @param createdAt creation time
     */
    public Appointment(long id, Student student, Teacher teacher, TimeSlot slot, String purpose,
                       LocalDateTime createdAt) {
        this(id, student, teacher, slot, null, purpose, AppointmentStatus.PENDING, null, createdAt, createdAt);
    }

    /**
     * Creates an appointment with all data (used when loading from storage).
     *
     * @param id           id, 0 when not saved yet
     * @param student      the student
     * @param teacher      the teacher who owns the slot
     * @param slot         the booked slot
     * @param proposedSlot a slot proposed by the teacher, may be null
     * @param purpose      why the student wants to meet
     * @param status       the status
     * @param teacherNote  note of the teacher, may be null
     * @param createdAt    creation time
     * @param updatedAt    time of the last change
     */
    public Appointment(long id, Student student, Teacher teacher, TimeSlot slot, TimeSlot proposedSlot,
                       String purpose, AppointmentStatus status, String teacherNote,
                       LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.student = Objects.requireNonNull(student, "student");
        this.teacher = Objects.requireNonNull(teacher, "teacher");
        this.slot = Objects.requireNonNull(slot, "slot");
        if (slot.getTeacherId() != teacher.getId()) {
            throw ValidationException.forField("slotId", "The slot does not belong to this teacher.");
        }
        this.proposedSlot = proposedSlot;
        setPurpose(purpose);
        this.status = Objects.requireNonNull(status, "status");
        this.teacherNote = teacherNote;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    @Override
    public long getId() {
        return id;
    }

    /**
     * Sets the id after saving.
     *
     * @param id the new id
     */
    public void setId(long id) {
        this.id = id;
    }

    /**
     * Returns the student.
     *
     * @return the student
     */
    public Student getStudent() {
        return student;
    }

    /**
     * Returns the teacher.
     *
     * @return the teacher
     */
    public Teacher getTeacher() {
        return teacher;
    }

    /**
     * Returns the booked slot.
     *
     * @return the slot
     */
    public TimeSlot getSlot() {
        return slot;
    }

    /**
     * Returns the slot proposed by the teacher.
     *
     * @return the slot, or null when nothing is proposed
     */
    public TimeSlot getProposedSlot() {
        return proposedSlot;
    }

    /**
     * Returns the purpose.
     *
     * @return the purpose
     */
    public String getPurpose() {
        return purpose;
    }

    /**
     * Sets the purpose after validating it.
     *
     * @param purpose the new purpose
     */
    public final void setPurpose(String purpose) {
        this.purpose = Validator.requireText("purpose", purpose, Constants.MAX_SHORT_TEXT_LENGTH);
    }

    /**
     * Returns the status.
     *
     * @return the status
     */
    public AppointmentStatus getStatus() {
        return status;
    }

    /**
     * Returns the teacher's note.
     *
     * @return the note, may be null
     */
    public String getTeacherNote() {
        return teacherNote;
    }

    /**
     * Returns the creation time.
     *
     * @return the time
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the time of the last change.
     *
     * @return the time
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * The teacher approves a pending request.
     *
     * @param now the current time
     */
    public void approve(LocalDateTime now) {
        if (status != AppointmentStatus.PENDING) {
            throw new IllegalStatusTransitionException(status, AppointmentStatus.APPROVED);
        }
        moveTo(AppointmentStatus.APPROVED, now);
    }

    /**
     * The teacher rejects a pending request.
     *
     * @param note why (required)
     * @param now  the current time
     */
    public void reject(String note, LocalDateTime now) {
        String cleanNote = Validator.requireText("note", note, Constants.MAX_SHORT_TEXT_LENGTH);
        moveTo(AppointmentStatus.REJECTED, now);
        teacherNote = cleanNote;
    }

    /**
     * The teacher proposes another slot.
     *
     * @param newSlot the proposed slot of the same teacher
     * @param note    optional note
     * @param now     the current time
     */
    public void propose(TimeSlot newSlot, String note, LocalDateTime now) {
        if (newSlot == null || newSlot.getTeacherId() != teacher.getId()) {
            throw ValidationException.forField("slotId", "Choose one of your own slots.");
        }
        moveTo(AppointmentStatus.RESCHEDULE_PROPOSED, now);
        proposedSlot = newSlot;
        teacherNote = note;
    }

    /**
     * The student accepts the proposed slot: the booking moves to it and becomes APPROVED.
     *
     * @param now the current time
     */
    public void acceptProposal(LocalDateTime now) {
        if (status != AppointmentStatus.RESCHEDULE_PROPOSED || proposedSlot == null) {
            throw new IllegalStatusTransitionException(status, AppointmentStatus.APPROVED);
        }
        moveTo(AppointmentStatus.APPROVED, now);
        slot = proposedSlot;
        proposedSlot = null;
    }

    /**
     * The student declines the proposal, which cancels the appointment.
     *
     * @param now the current time
     */
    public void declineProposal(LocalDateTime now) {
        if (status != AppointmentStatus.RESCHEDULE_PROPOSED) {
            throw new IllegalStatusTransitionException(status, AppointmentStatus.CANCELLED);
        }
        moveTo(AppointmentStatus.CANCELLED, now);
    }

    /**
     * The student cancels the appointment.
     *
     * @param now the current time
     */
    public void cancel(LocalDateTime now) {
        moveTo(AppointmentStatus.CANCELLED, now);
    }

    /**
     * Marks an approved appointment as completed.
     *
     * @param now the current time
     */
    public void complete(LocalDateTime now) {
        moveTo(AppointmentStatus.COMPLETED, now);
    }

    /**
     * Captures the current state as an immutable snapshot.
     *
     * @return the snapshot
     */
    public AppointmentSnapshot snapshot() {
        return AppointmentSnapshot.of(this);
    }

    private void moveTo(AppointmentStatus next, LocalDateTime now) {
        // OOP[Exception Handling]: custom unchecked exception thrown when the state machine forbids the change
        if (!status.canTransitionTo(next)) {
            throw new IllegalStatusTransitionException(status, next);
        }
        status = next;
        touch(now);
    }

    // OOP[Access Modifiers]: package-private - only classes of the model package may stamp the update time
    void touch(LocalDateTime now) {
        updatedAt = Objects.requireNonNull(now, "now");
    }

    /**
     * Orders by slot start time, then id.
     *
     * @param other the other appointment
     * @return negative, zero or positive
     */
    @Override
    public int compareTo(Appointment other) {
        return BY_SLOT_TIME.compare(this, other);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Appointment other && id == other.id && student.equals(other.student)
                && slot.equals(other.slot);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, student, slot);
    }

    @Override
    public String toString() {
        return "Appointment#" + id + " " + status.getLabel() + " " + student.getName() + " -> "
                + teacher.getName() + " " + slot;
    }

    // OOP[Nested Classes]: private static nested class, needs no reference to an outer object
    private static final class BySlotTime implements Comparator<Appointment> {
        @Override
        public int compare(Appointment a, Appointment b) {
            int byTime = a.slot.getStartDateTime().compareTo(b.slot.getStartDateTime());
            return byTime != 0 ? byTime : Long.compare(a.id, b.id);
        }
    }

    private static final class NewestFirst implements Comparator<Appointment> {
        @Override
        public int compare(Appointment a, Appointment b) {
            int byCreated = b.createdAt.compareTo(a.createdAt);
            return byCreated != 0 ? byCreated : Long.compare(b.id, a.id);
        }
    }
}
