package com.uniconnect.model;

import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Validator;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;

/**
 * One weekly class in a teacher's timetable.
 */
public class Schedule implements Identifiable {

    private long id;
    private final long teacherId;
    private final DayOfWeek dayOfWeek;
    private final TimeRange timeRange;
    private final String courseCode;
    private final String room;

    /**
     * Creates a timetable entry.
     *
     * @param id         id, 0 when not saved yet
     * @param teacherId  owning teacher
     * @param dayOfWeek  weekday
     * @param start      start time
     * @param end        end time
     * @param courseCode course code
     * @param room       room name
     */
    public Schedule(long id, long teacherId, DayOfWeek dayOfWeek, LocalTime start, LocalTime end,
                    String courseCode, String room) {
        // OOP[Constructors]: this(...) chaining, the time pair is wrapped into a TimeRange
        this(id, teacherId, dayOfWeek, new TimeRange(start, end), courseCode, room);
    }

    /**
     * Creates a timetable entry from a ready time range.
     *
     * @param id         id, 0 when not saved yet
     * @param teacherId  owning teacher
     * @param dayOfWeek  weekday
     * @param timeRange  class time
     * @param courseCode course code
     * @param room       room name
     */
    public Schedule(long id, long teacherId, DayOfWeek dayOfWeek, TimeRange timeRange,
                    String courseCode, String room) {
        this.id = id;
        this.teacherId = teacherId;
        this.dayOfWeek = Objects.requireNonNull(dayOfWeek, "dayOfWeek");
        this.timeRange = Objects.requireNonNull(timeRange, "timeRange");
        this.courseCode = Validator.requireText("courseCode", courseCode, 20);
        this.room = Validator.requireText("room", room, 40);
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
     * Returns the owning teacher id.
     *
     * @return the teacher id
     */
    public long getTeacherId() {
        return teacherId;
    }

    /**
     * Returns the weekday.
     *
     * @return the day
     */
    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    /**
     * Returns the class time.
     *
     * @return the time range
     */
    public TimeRange getTimeRange() {
        return timeRange;
    }

    /**
     * Returns the course code.
     *
     * @return the code
     */
    public String getCourseCode() {
        return courseCode;
    }

    /**
     * Returns the room.
     *
     * @return the room
     */
    public String getRoom() {
        return room;
    }

    @Override
    public String toString() {
        return dayOfWeek + " " + timeRange + " " + courseCode + " @ " + room;
    }
}
