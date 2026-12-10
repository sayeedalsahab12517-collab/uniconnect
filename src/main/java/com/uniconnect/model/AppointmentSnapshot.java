package com.uniconnect.model;

import java.time.LocalDateTime;

/**
 * An immutable picture of an appointment at one moment, used for history and events.
 */
// OOP[Cloning and Snapshot]: immutable snapshot, final class, final fields, no setters
public final class AppointmentSnapshot {

    private final long appointmentId;
    private final long studentId;
    private final String studentName;
    private final long teacherId;
    private final String teacherName;
    private final long slotId;
    private final LocalDateTime slotStart;
    private final AppointmentStatus status;
    private final String purpose;
    private final String teacherNote;
    private final LocalDateTime takenAt;

    private AppointmentSnapshot(Appointment appointment) {
        this.appointmentId = appointment.getId();
        this.studentId = appointment.getStudent().getId();
        this.studentName = appointment.getStudent().getName();
        this.teacherId = appointment.getTeacher().getId();
        this.teacherName = appointment.getTeacher().getName();
        this.slotId = appointment.getSlot().getId();
        this.slotStart = appointment.getSlot().getStartDateTime();
        this.status = appointment.getStatus();
        this.purpose = appointment.getPurpose();
        this.teacherNote = appointment.getTeacherNote();
        this.takenAt = appointment.getUpdatedAt();
    }

    /**
     * Captures the current state of an appointment.
     *
     * @param appointment the appointment
     * @return the snapshot
     */
    public static AppointmentSnapshot of(Appointment appointment) {
        return new AppointmentSnapshot(appointment);
    }

    /**
     * Returns the appointment id.
     *
     * @return the id
     */
    public long getAppointmentId() {
        return appointmentId;
    }

    /**
     * Returns the student id.
     *
     * @return the id
     */
    public long getStudentId() {
        return studentId;
    }

    /**
     * Returns the student name.
     *
     * @return the name
     */
    public String getStudentName() {
        return studentName;
    }

    /**
     * Returns the teacher id.
     *
     * @return the id
     */
    public long getTeacherId() {
        return teacherId;
    }

    /**
     * Returns the teacher name.
     *
     * @return the name
     */
    public String getTeacherName() {
        return teacherName;
    }

    /**
     * Returns the id of the booked slot.
     *
     * @return the slot id
     */
    public long getSlotId() {
        return slotId;
    }

    /**
     * Returns the start of the booked slot.
     *
     * @return the date and time
     */
    public LocalDateTime getSlotStart() {
        return slotStart;
    }

    /**
     * Returns the status at the time of the snapshot.
     *
     * @return the status
     */
    public AppointmentStatus getStatus() {
        return status;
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
     * Returns the teacher's note.
     *
     * @return the note, may be null
     */
    public String getTeacherNote() {
        return teacherNote;
    }

    /**
     * Returns when the appointment was last changed.
     *
     * @return the time
     */
    public LocalDateTime getTakenAt() {
        return takenAt;
    }

    @Override
    public String toString() {
        return "Appointment#" + appointmentId + " " + status.getLabel() + " " + studentName + " -> "
                + teacherName + " at " + slotStart;
    }
}
