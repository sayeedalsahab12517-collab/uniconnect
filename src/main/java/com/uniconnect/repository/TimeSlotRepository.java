package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.TimeSlot;
import java.time.LocalDate;
import java.util.List;

/**
 * Storage contract for consultation slots.
 */
public interface TimeSlotRepository extends Repository<TimeSlot> {

    /**
     * Lists the slots of a teacher between two dates, oldest first.
     *
     * @param teacherId the teacher
     * @param from      first date (inclusive)
     * @param to        last date (inclusive)
     * @return the slots
     */
    List<TimeSlot> findByTeacherBetween(long teacherId, LocalDate from, LocalDate to);

    /**
     * Lists every slot of a teacher, oldest first.
     *
     * @param teacherId the teacher
     * @return the slots
     */
    List<TimeSlot> findByTeacher(long teacherId);

    /**
     * Changes only the status of a slot.
     *
     * @param slotId the slot
     * @param status the new status
     */
    void updateStatus(long slotId, SlotStatus status);

    /**
     * Counts the open (AVAILABLE) future slots of a teacher.
     *
     * @param teacherId the teacher
     * @param from      first date that counts
     * @return the number of available slots
     */
    long countAvailableFrom(long teacherId, LocalDate from);
}
