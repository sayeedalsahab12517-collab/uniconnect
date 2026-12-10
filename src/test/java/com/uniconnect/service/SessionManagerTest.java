package com.uniconnect.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.MutableClock;
import com.uniconnect.model.Role;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class SessionManagerTest {
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-07T04:00:00Z"));
    private final SessionManager sessions = new SessionManager(clock, Duration.ofHours(1));

    @Test
    void createdSessionCanBeLookedUp() {
        String token = sessions.createSession(5L, Role.STUDENT);
        assertEquals(5L, sessions.lookup(token).orElseThrow().getUserId());
    }

    @Test
    void tokensAreRandomAndLong() {
        String first = sessions.createSession(1L, Role.ADMIN);
        String second = sessions.createSession(1L, Role.ADMIN);
        assertNotEquals(first, second);
        assertTrue(first.length() >= 40);
    }

    @Test
    void sessionExpires() {
        String token = sessions.createSession(5L, Role.TEACHER);
        clock.advance(Duration.ofHours(2));
        assertTrue(sessions.lookup(token).isEmpty());
    }

    @Test
    void invalidatedSessionIsGone() {
        String token = sessions.createSession(5L, Role.TEACHER);
        sessions.invalidate(token);
        assertTrue(sessions.lookup(token).isEmpty());
    }

    @Test
    void purgeRemovesOnlyExpiredSessions() {
        sessions.createSession(1L, Role.STUDENT);
        clock.advance(Duration.ofMinutes(90));
        sessions.createSession(2L, Role.STUDENT);
        assertEquals(1, sessions.purgeExpired());
        assertEquals(1, sessions.size());
    }

    @Test
    void singletonAlwaysReturnsTheSameInstance() {
        assertSame(SessionManager.getInstance(), SessionManager.getInstance());
    }
}
