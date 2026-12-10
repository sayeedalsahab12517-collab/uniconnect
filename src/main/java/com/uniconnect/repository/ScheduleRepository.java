package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Schedule;
import java.util.List;

/**
 * Storage contract for class timetable entries.
 */
public interface ScheduleRepository extends Repository<Schedule> {

    /**
     * Lists the class schedule of a teacher.
     *
     * @param teacherId the teacher
     * @return the entries ordered by weekday and start time
     */
    List<Schedule> findByTeacher(long teacherId);
}
