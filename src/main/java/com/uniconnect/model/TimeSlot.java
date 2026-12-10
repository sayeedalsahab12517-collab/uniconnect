package com.uniconnect.model;

import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.interfaces.Bookable;
import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.DateTimeUtil;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Objects;

/**
 * A consultation slot offered by a teacher on one date.
 */
// OOP[Interfaces]: one class implementing several interfaces (Identifiable, Bookable, Comparable, Cloneable)
public class TimeSlot implements Identifiable, Bookable, Comparable<TimeSlot>, Cloneable {

    private long id;
    private final long teacherId;
    private final LocalDate date;
    private final TimeRange timeRange;
    private SlotStatus status;

    /**
     * Creates an available slot.
     *
     * @param id        id, 0 when not saved yet
     * @param teacherId owning teacher
     * @param date      the date
     * @param start     start time
     * @param end       end time
     */
    public TimeSlot(long id, long teacherId, LocalDate date, LocalTime start, LocalTime end) {
        this(id, teacherId, date, start, end, SlotStatus.AVAILABLE);
    }

    /**
     * Creates a slot with a given status (used when loading from storage).
     *
     * @param id        id, 0 when not saved yet
     * @param teacherId owning teacher
     * @param date      the date
     * @param start     start time
     * @param end       end time
     * @param status    the status
     */
    public TimeSlot(long id, long teacherId, LocalDate date, LocalTime start, LocalTime end, SlotStatus status) {
        this.id = id;
        this.teacherId = teacherId;
        this.date = Objects.requireNonNull(date, "date");
        this.timeRange = new TimeRange(start, end);
        this.status = Objects.requireNonNull(status, "status");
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
     * Returns the date.
     *
     * @return the date
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * Returns the time range.
     *
     * @return the time range
     */
    public TimeRange getTimeRange() {
        return timeRange;
    }

    /**
     * Returns the start time.
     *
     * @return the start
     */
    public LocalTime getStart() {
        return timeRange.getStart();
    }

    /**
     * Returns the end time.
     *
     * @return the end
     */
    public LocalTime getEnd() {
        return timeRange.getEnd();
    }

    /**
     * Returns the date and start time together.
     *
     * @return start date-time
     */
    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(date, timeRange.getStart());
    }

    /**
     * Returns the status.
     *
     * @return the status
     */
    public SlotStatus getStatus() {
        return status;
    }

    /**
     * Sets the status (used for blocking and unblocking).
     *
     * @param status the new status
     */
    public void setStatus(SlotStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    /**
     * Tells whether the slot starts before now.
     *
     * @param clock the clock
     * @return {@code true} when in the past
     */
    public boolean isInPast(Clock clock) {
        return DateTimeUtil.isPast(date, timeRange.getStart(), clock);
    }

    /**
     * Tells whether this slot overlaps another slot of the same teacher on the same date.
     *
     * @param other the other slot
     * @return {@code true} when they clash
     */
    public boolean overlaps(TimeSlot other) {
        return teacherId == other.teacherId && date.equals(other.date) && timeRange.overlaps(other.timeRange);
    }

    @Override
    public boolean isBookable() {
        return status == SlotStatus.AVAILABLE;
    }

    @Override
    public void markBooked() throws SlotAlreadyBookedException {
        if (!isBookable()) {
            // OOP[Exception Handling]: throw statement raising the checked exception
            throw new SlotAlreadyBookedException(id);
        }
        status = SlotStatus.BOOKED;
    }

    @Override
    public void release() {
        if (status == SlotStatus.BOOKED) {
            status = SlotStatus.AVAILABLE;
        }
    }

    /**
     * Orders slots by date, then start time.
     *
     * @param other the other slot
     * @return negative, zero or positive
     */
    // OOP[Comparable and Comparator]: natural ordering of slots by date and start time
    @Override
    public int compareTo(TimeSlot other) {
        int byDate = date.compareTo(other.date);
        return byDate != 0 ? byDate : timeRange.getStart().compareTo(other.timeRange.getStart());
    }

    /**
     * Creates an independent copy of this slot.
     *
     * @return the copy
     */
    // OOP[Cloning and Snapshot]: proper clone() - Cloneable, covariant return type, CloneNotSupportedException handled
    @Override
    public TimeSlot clone() {
        try {
            return (TimeSlot) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("TimeSlot implements Cloneable", e);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TimeSlot other)) {
            return false;
        }
        return id == other.id && teacherId == other.teacherId && date.equals(other.date)
                && timeRange.equals(other.timeRange);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, teacherId, date, timeRange);
    }

    @Override
    public String toString() {
        return date + " " + timeRange + " [" + status.getLabel() + "]";
    }
}
