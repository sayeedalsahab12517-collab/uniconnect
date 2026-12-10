package com.uniconnect.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.uniconnect.MutableClock;
import com.uniconnect.exception.RateLimitedException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LoginRateLimiterTest {
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-07T04:00:00Z"));
    private final LoginRateLimiter limiter = new LoginRateLimiter(clock, 3, Duration.ofMinutes(10));

    @Test
    void blocksAfterTheMaximumNumberOfFailures() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure("ip|a@uni.edu");
        }
        assertThrows(RateLimitedException.class, () -> limiter.checkAllowed("ip|a@uni.edu"));
    }

    @Test
    void otherKeysAreNotAffected() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure("ip|a@uni.edu");
        }
        assertDoesNotThrow(() -> limiter.checkAllowed("ip|b@uni.edu"));
    }

    @Test
    void failuresExpireAfterTheWindow() {
        for (int i = 0; i < 3; i++) {
            limiter.recordFailure("k");
        }
        clock.advance(Duration.ofMinutes(11));
        assertDoesNotThrow(() -> limiter.checkAllowed("k"));
    }

    @Test
    void successfulLoginClearsTheCounter() {
        limiter.recordFailure("k");
        limiter.recordFailure("k");
        limiter.recordSuccess("k");
        limiter.recordFailure("k");
        assertDoesNotThrow(() -> limiter.checkAllowed("k"));
    }
}
