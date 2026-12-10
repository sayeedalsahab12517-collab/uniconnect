package com.uniconnect.interfaces;

/**
 * Runs work inside one transaction. Services use this interface so they never see JDBC.
 */
// OOP[SOLID]: DIP - services depend on this abstraction; the Database class (or a fake in the demo) implements it
public interface TransactionRunner {
    /**
     * Runs the work and commits when it returns, or rolls everything back when it throws.
     * If a transaction is already open on the current thread the work joins it.
     *
     * @param work the work
     * @param <T>  result type
     * @param <E>  checked exception the work may throw
     * @return the result of the work
     * @throws E when the work fails (after the rollback)
     */
    <T, E extends Exception> T inTransaction(TransactionWork<T, E> work) throws E;
}
