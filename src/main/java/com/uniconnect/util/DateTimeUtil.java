package com.uniconnect.util;

import com.uniconnect.exception.ValidationException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Date and time parsing and formatting helpers that use an injected {@link Clock}.
 */
public final class DateTimeUtil {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private DateTimeUtil() {
    }

    /**
     * Returns the current local date and time of a clock.
     *
     * @param clock the clock
     * @return now
     */
    public static LocalDateTime now(Clock clock) {
        return LocalDateTime.now(clock);
    }

    /**
     * Returns the current local date of a clock.
     *
     * @param clock the clock
     * @return today
     */
    public static LocalDate today(Clock clock) {
        return LocalDate.now(clock);
    }

    /**
     * Tells whether a date and time lie before now.
     *
     * @param date  the date
     * @param time  the time of day
     * @param clock the clock
     * @return {@code true} when in the past
     */
    public static boolean isPast(LocalDate date, LocalTime time, Clock clock) {
        return LocalDateTime.of(date, time).isBefore(now(clock));
    }

    /**
     * Parses an ISO date such as {@code 2026-12-05}.
     *
     * @param field field name for the error message
     * @param text  the text
     * @return the date
     */
    public static LocalDate parseDate(String field, String text) {
        // OOP[Exception Handling]: catching a JDK exception and rethrowing our own
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException | NullPointerException e) {
            throw ValidationException.forField(field, "Use a date like 2026-12-05.");
        }
    }

    /**
     * Parses a time in {@code HH:mm} format.
     *
     * @param field field name for the error message
     * @param text  the text
     * @return the time
     */
    public static LocalTime parseTime(String field, String text) {
        try {
            return LocalTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException | NullPointerException e) {
            throw ValidationException.forField(field, "Use a time like 09:30.");
        }
    }

    /**
     * Parses a day name such as {@code MONDAY} (case-insensitive).
     *
     * @param field field name for the error message
     * @param text  the text
     * @return the day of week
     */
    public static DayOfWeek parseDay(String field, String text) {
        try {
            return DayOfWeek.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ValidationException.forField(field, "Use a day name like MONDAY.");
        }
    }

    /**
     * Formats a time as {@code HH:mm}.
     *
     * @param time the time
     * @return the text
     */
    public static String formatTime(LocalTime time) {
        return TIME_FORMAT.format(time);
    }
}
