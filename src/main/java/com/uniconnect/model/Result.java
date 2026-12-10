package com.uniconnect.model;

import java.util.Optional;
import java.util.function.Function;

/**
 * Outcome of an operation: either a value or an error message.
 *
 * @param <T> type of the value
 */
// OOP[Generics]: generic class with a type parameter and generic methods
public final class Result<T> {

    private final T value;
    private final String error;

    private Result(T value, String error) {
        this.value = value;
        this.error = error;
    }

    /**
     * Creates a successful result.
     *
     * @param value the value
     * @param <T>   value type
     * @return the result
     */
    public static <T> Result<T> ok(T value) {
        return new Result<>(value, null);
    }

    /**
     * Creates a failed result.
     *
     * @param error the reason
     * @param <T>   value type
     * @return the result
     */
    public static <T> Result<T> fail(String error) {
        return new Result<>(null, error);
    }

    /**
     * Tells whether the operation succeeded.
     *
     * @return {@code true} on success
     */
    public boolean isOk() {
        return error == null;
    }

    /**
     * Returns the value.
     *
     * @return the value, empty on failure
     */
    public Optional<T> getValue() {
        return Optional.ofNullable(value);
    }

    /**
     * Returns the error.
     *
     * @return the reason, empty on success
     */
    public Optional<String> getError() {
        return Optional.ofNullable(error);
    }

    /**
     * Converts the value with a function; failures stay failures.
     *
     * @param mapper the conversion
     * @param <R>    new value type
     * @return the converted result
     */
    public <R> Result<R> map(Function<? super T, ? extends R> mapper) {
        return isOk() ? ok(mapper.apply(value)) : fail(error);
    }

    @Override
    public String toString() {
        return isOk() ? "Ok(" + value + ")" : "Fail(" + error + ")";
    }
}
