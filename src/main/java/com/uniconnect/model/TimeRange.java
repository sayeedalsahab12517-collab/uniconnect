package com.uniconnect.model;

import com.uniconnect.util.DateTimeUtil;
import com.uniconnect.util.Validator;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Objects;

/**
 * An immutable start/end time of one day.
 */
// OOP[Final Keyword]: final class, immutable value object that cannot be subclassed
// OOP[Encapsulation]: immutable value-like class, all fields private final and no setters
public final class TimeRange {

    private final LocalTime start;
    private final LocalTime end;

    /**
     * Creates a range.
     *
     * @param start start time, must be before end
     * @param end   end time
     */
    public TimeRange(LocalTime start, LocalTime end) {
        Validator.timeRange(start, end);
        this.start = start;
        this.end = end;
    }

    /**
     * Returns the start time.
     *
     * @return the start
     */
    public LocalTime getStart() {
        return start;
    }

    /**
     * Returns the end time.
     *
     * @return the end
     */
    public LocalTime getEnd() {
        return end;
    }

    /**
     * Returns the length in minutes.
     *
     * @return minutes
     */
    public long minutes() {
        return Duration.between(start, end).toMinutes();
    }

    /**
     * Tells whether two ranges share any time (touching ends do not overlap).
     *
     * @param other the other range
     * @return {@code true} when they overlap
     */
    public boolean overlaps(TimeRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    /**
     * Compares by start and end time.
     *
     * @param o the other object
     * @return {@code true} when equal
     */
    // OOP[equals hashCode toString]: equals and hashCode use the same fields
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TimeRange other)) {
            return false;
        }
        return start.equals(other.start) && end.equals(other.end);
    }

    @Override
    public int hashCode() {
        return Objects.hash(start, end);
    }

    /**
     * Returns "HH:mm-HH:mm".
     *
     * @return the text
     */
    @Override
    public String toString() {
        return DateTimeUtil.formatTime(start) + "-" + DateTimeUtil.formatTime(end);
    }
}
