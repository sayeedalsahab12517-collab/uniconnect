package com.uniconnect.interfaces;

/**
 * A block of work that must succeed or fail as one unit.
 *
 * @param <T> type of the result
 * @param <E> checked exception type the work may throw
 */
@FunctionalInterface
// OOP[Generics]: generic functional interface, the exception type E is a type parameter too
public interface TransactionWork<T, E extends Exception> {
    /**
     * Runs the work.
     *
     * @return the result
     * @throws E when the work fails
     */
    T run() throws E;
}
