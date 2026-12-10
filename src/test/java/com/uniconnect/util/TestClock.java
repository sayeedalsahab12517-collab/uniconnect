package com.uniconnect.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock tests can move forward, so expiry and time windows are tested without sleeping. */
public final class TestClock extends Clock {
    private Instant now;

    /**
     * Creates a clock stopped at the given instant.
     *
     * @param start the starting instant, for example {@code 2026-12-07T04:00:00Z}
     */
    public TestClock(String start) {
        this.now = Instant.parse(start);
    }

    /**
     * Moves the clock forward.
     *
     * @param amount how far to move
     */
    public void advance(Duration amount) {
        now = now.plus(amount);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return now;
    }
}
