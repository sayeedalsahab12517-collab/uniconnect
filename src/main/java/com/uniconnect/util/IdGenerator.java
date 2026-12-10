package com.uniconnect.util;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Hands out ids for objects that live only in memory (demo, tests).
 * Database-backed entities get their ids from the database instead.
 */
public final class IdGenerator {

    private static final AtomicLong COUNTER;

    // OOP[Static Members]: static initializer block runs once when the class is loaded
    static {
        COUNTER = new AtomicLong(0L);
    }

    private IdGenerator() {
    }

    /**
     * Returns the next unused id.
     *
     * @return a positive id
     */
    public static long nextId() {
        return COUNTER.incrementAndGet();
    }

    /**
     * Makes sure future ids are larger than an id that already exists.
     *
     * @param usedId an id that is already in use
     */
    public static void reserve(long usedId) {
        COUNTER.accumulateAndGet(usedId, Math::max);
    }

    /**
     * Builds a readable code such as {@code STU-0007}.
     *
     * @param prefix the letters in front
     * @return the code
     */
    public static String nextCode(String prefix) {
        return String.format("%s-%04d", prefix, nextId());
    }
}
