package com.uniconnect.util;

import com.uniconnect.exception.ValidationException;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Input validation helpers. Every method returns the cleaned value or throws a {@link ValidationException}.
 */
public final class Validator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");

    private Validator() {
    }

    /**
     * Validates and normalises an e-mail address (trimmed, lower case).
     *
     * @param value the raw e-mail
     * @return the cleaned e-mail
     */
    public static String email(String value) {
        String text = value == null ? "" : value.trim();
        if (text.length() > Constants.MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(text).matches()) {
            throw ValidationException.forField("email", "Enter a valid email address.");
        }
        return text.toLowerCase(Locale.ROOT);
    }

    /**
     * Validates a person name (2 to 100 characters).
     *
     * @param value the raw name
     * @return the trimmed name
     */
    public static String name(String value) {
        String text = value == null ? "" : value.trim();
        if (text.length() < 2 || text.length() > Constants.MAX_NAME_LENGTH) {
            throw ValidationException.forField("name", "Name must be 2 to 100 characters.");
        }
        return text;
    }

    /**
     * Validates a clear-text password: at least 8 characters with a letter and a digit.
     *
     * @param value the password
     * @return the same password
     */
    public static String password(String value) {
        boolean longEnough = value != null && value.length() >= Constants.MIN_PASSWORD_LENGTH;
        boolean hasLetter = longEnough && value.chars().anyMatch(Character::isLetter);
        boolean hasDigit = longEnough && value.chars().anyMatch(Character::isDigit);
        if (!(longEnough && hasLetter && hasDigit)) {
            throw ValidationException.forField("password",
                    "Password must be at least 8 characters and contain a letter and a digit.");
        }
        return value;
    }

    /**
     * Requires a non-blank text that is not longer than a limit.
     *
     * @param field     field name used in the error
     * @param value     the raw text
     * @param maxLength the longest allowed length
     * @return the trimmed text
     */
    public static String requireText(String field, String value, int maxLength) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw ValidationException.forField(field, "This field is required.");
        }
        return limitLength(field, text, maxLength);
    }

    /**
     * Accepts a text that may be empty but not longer than a limit.
     *
     * @param field     field name used in the error
     * @param value     the raw text, may be null
     * @param maxLength the longest allowed length
     * @return the trimmed text, empty when the input was null
     */
    public static String optionalText(String field, String value, int maxLength) {
        String text = value == null ? "" : value.trim();
        return limitLength(field, text, maxLength);
    }

    /**
     * Requires an integer inside a range.
     *
     * @param field field name used in the error
     * @param value the number
     * @param min   smallest allowed value
     * @param max   largest allowed value
     * @return the same number
     */
    public static int range(String field, int value, int min, int max) {
        if (value < min || value > max) {
            throw ValidationException.forField(field, "Must be between " + min + " and " + max + ".");
        }
        return value;
    }

    /**
     * Requires that a start time is strictly before an end time.
     *
     * @param start start time
     * @param end   end time
     */
    public static void timeRange(LocalTime start, LocalTime end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw ValidationException.forField("end", "End time must be after start time.");
        }
    }

    /**
     * Checks that several fields are filled in and reports all missing ones at once.
     *
     * @param namesAndValues alternating field name and value: name1, value1, name2, value2, ...
     */
    // OOP[Varargs and Switch Expressions]: varargs parameter accepts any number of name/value pairs
    public static void requireAll(String... namesAndValues) {
        if (namesAndValues.length % 2 != 0) {
            throw new IllegalArgumentException("requireAll needs name/value pairs");
        }
        Map<String, String> missing = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            String value = namesAndValues[i + 1];
            if (value == null || value.isBlank()) {
                missing.put(namesAndValues[i], "This field is required.");
            }
        }
        if (!missing.isEmpty()) {
            throw new ValidationException(ValidationException.DEFAULT_MESSAGE, missing);
        }
    }

    private static String limitLength(String field, String text, int maxLength) {
        if (text.length() > maxLength) {
            throw ValidationException.forField(field, "Must be at most " + maxLength + " characters.");
        }
        return text;
    }
}
