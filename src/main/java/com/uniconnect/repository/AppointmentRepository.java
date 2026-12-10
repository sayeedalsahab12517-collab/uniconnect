package com.uniconnect.repository;

import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Storage contract for appointments.
 */
public interface AppointmentRepository extends Repository<Appointment> {

    /**
     * Inserts a new appointment. The database allows only one active appointment per slot.
     *
     * @param appointment the appointment with id 0
     * @return the stored appointment with its new id
     * @throws SlotAlreadyBookedException when another active appointment already holds the slot
     */
    Appointment insertBooking(Appointment appointment) throws SlotAlreadyBookedException;

    /**
     * Updates an existing appointment (status, notes, slots).
     *
     * @param appointment the appointment with its id
     * @throws SlotAlreadyBookedException when the new slot is held by another appointment
     */
    void updateBooking(Appointment appointment) throws SlotAlreadyBookedException;

    /**
     * Lists the appointments of a student, newest first.
     *
     * @param studentId the student
     * @return the appointments
     */
    List<Appointment> findByStudent(long studentId);

    /**
     * Lists the appointments addressed to a teacher, newest first.
     *
     * @param teacherId the teacher
     * @return the appointments
     */
    List<Appointment> findByTeacher(long teacherId);

    /**
     * Counts pending or approved appointments of a student on a slot date.
     *
     * @param studentId the student
     * @param date      the slot date
     * @return the number of active appointments
     */
    long countActiveForStudentOn(long studentId, LocalDate date);

    /**
     * Tells whether a student already has an active appointment on a slot.
     *
     * @param slotId the slot
     * @return {@code true} when an active appointment holds the slot
     */
    boolean slotHasActiveAppointment(long slotId);

    /**
     * Tells whether a slot is used by an APPROVED appointment.
     *
     * @param slotId the slot
     * @return {@code true} when an approved appointment uses it
     */
    boolean slotHasApprovedAppointment(long slotId);

    /**
     * Finds approved appointments whose slot has already ended.
     *
     * @param now the current time
     * @return the appointments that can be completed
     */
    List<Appointment> findApprovedEndedBefore(LocalDateTime now);

    /**
     * Counts all appointments grouped by status.
     *
     * @return a status to count map (every status present)
     */
    Map<AppointmentStatus, Long> countByStatus();
}
