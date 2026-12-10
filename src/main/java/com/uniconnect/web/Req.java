package com.uniconnect.web;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.uniconnect.exception.ValidationException;
import io.javalin.http.Context;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads a JSON request body and turns text into typed values. Bad input becomes a
 * {@link ValidationException}, which the {@link ErrorMapper} answers with HTTP 400.
 */
public final class Req {
    private final JsonObject body;

    private Req(JsonObject body) {
        this.body = body;
    }

    /**
     * Parses the request body as a JSON object (an empty body is an empty object).
     *
     * @param ctx the request context
     * @return the parsed request
     */
    public static Req of(Context ctx) {
        String text = ctx.body();
        if (text == null || text.isBlank()) {
            return new Req(new JsonObject());
        }
        try {
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) {
                throw new ValidationException("The request body must be a JSON object.");
            }
            return new Req(parsed.getAsJsonObject());
        } catch (JsonParseException e) {
            throw new ValidationException("The request body is not valid JSON.");
        }
    }

    /**
     * Reads a text field.
     *
     * @param name the JSON field
     * @return the text, or an empty string when missing
     */
    public String text(String name) {
        JsonElement element = body.get(name);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return "";
        }
        return element.getAsString();
    }

    /**
     * Reads a numeric id or number field.
     *
     * @param name the JSON field
     * @return the number
     */
    public long number(String name) {
        try {
            return Long.parseLong(text(name).trim());
        } catch (NumberFormatException e) {
            throw fieldError(name, "Enter a valid number.");
        }
    }

    /**
     * Reads an optional integer field.
     *
     * @param name     the JSON field
     * @param fallback value used when the field is missing
     * @return the integer
     */
    public int integer(String name, int fallback) {
        return text(name).isBlank() ? fallback : (int) number(name);
    }

    /**
     * Reads a boolean field.
     *
     * @param name the JSON field
     * @return true only when the field is the boolean true
     */
    public boolean flag(String name) {
        return Boolean.parseBoolean(text(name));
    }

    /**
     * Reads an ISO date field.
     *
     * @param name the JSON field
     * @return the date
     */
    public LocalDate date(String name) {
        try {
            return LocalDate.parse(text(name).trim());
        } catch (DateTimeParseException e) {
            throw fieldError(name, "Enter a valid date.");
        }
    }

    /**
     * Reads an HH:mm time field.
     *
     * @param name the JSON field
     * @return the time
     */
    public LocalTime time(String name) {
        try {
            return LocalTime.parse(text(name).trim());
        } catch (DateTimeParseException e) {
            throw fieldError(name, "Enter a valid time.");
        }
    }

    /**
     * Reads a day-of-week field such as MONDAY.
     *
     * @param name the JSON field
     * @return the day
     */
    public DayOfWeek day(String name) {
        return parseDay(name, text(name));
    }

    /**
     * Parses a day-of-week text taken from a body or a query parameter.
     *
     * @param field the field name used in the error message
     * @param value the text
     * @return the day
     */
    public static DayOfWeek parseDay(String field, String value) {
        try {
            return DayOfWeek.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw fieldError(field, "Choose a day of the week.");
        }
    }

    /**
     * Parses an enum value from text.
     *
     * @param type  the enum class
     * @param field the field name used in the error message
     * @param value the text
     * @param <E>   the enum type
     * @return the constant
     */
    public static <E extends Enum<E>> E parseEnum(Class<E> type, String field, String value) {
        try {
            return Enum.valueOf(type, value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw fieldError(field, "Choose a valid option.");
        }
    }

    /**
     * Copies the named text fields into a map (used for role specific user attributes).
     *
     * @param names the fields to copy
     * @return a map with only the non-blank fields
     */
    public Map<String, String> textMap(String... names) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String name : names) {
            String value = text(name);
            if (!value.isBlank()) {
                result.put(name, value);
            }
        }
        return result;
    }

    /**
     * Reads a path parameter as a number.
     *
     * @param ctx  the request context
     * @param name the path parameter
     * @return the number
     */
    public static long pathId(Context ctx, String name) {
        try {
            return Long.parseLong(ctx.pathParam(name));
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid identifier.");
        }
    }

    private static ValidationException fieldError(String field, String message) {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put(field, message);
        return new ValidationException("Please fix the highlighted fields.", errors);
    }
}
