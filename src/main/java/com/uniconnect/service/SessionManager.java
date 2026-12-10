package com.uniconnect.service;

import com.uniconnect.model.Role;
import com.uniconnect.util.Constants;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side session store. The browser only holds a random token; user id and role stay on the server.
 */
// OOP[Design Patterns]: Singleton - one shared SessionManager obtained with getInstance()
public class SessionManager {

    private static final int TOKEN_BYTES = 32;

    private static volatile SessionManager instance;

    private final Clock clock;
    private final Duration lifetime;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    /**
     * Creates a session store. The application normally uses {@link #getInstance()}; tests create their own
     * store with a fixed clock.
     *
     * @param clock    the time source
     * @param lifetime how long a session stays valid
     */
    public SessionManager(Clock clock, Duration lifetime) {
        this.clock = clock;
        this.lifetime = lifetime;
    }

    /**
     * Returns the shared session store, creating it on first use.
     *
     * @return the single instance
     */
    public static SessionManager getInstance() {
        SessionManager local = instance;
        if (local == null) {
            // OOP[Multithreading]: synchronized block with double-checked locking creates the singleton once
            synchronized (SessionManager.class) {
                local = instance;
                if (local == null) {
                    local = new SessionManager(Clock.systemUTC(), Constants.SESSION_LIFETIME);
                    instance = local;
                }
            }
        }
        return local;
    }

    /**
     * Starts a session.
     *
     * @param userId the signed-in user
     * @param role   the user's role
     * @return a random URL-safe token to put in the cookie
     */
    public String createSession(long userId, Role role) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = clock.instant();
        sessions.put(token, new Session(token, userId, role, now, now.plus(lifetime)));
        return token;
    }

    /**
     * Finds the session of a token. Expired sessions are removed and not returned.
     *
     * @param token the cookie value, may be null
     * @return the session, or empty when unknown or expired
     */
    public Optional<Session> lookup(String token) {
        if (token == null) {
            return Optional.empty();
        }
        Session session = sessions.get(token);
        if (session == null) {
            return Optional.empty();
        }
        if (session.isExpiredAt(clock.instant())) {
            sessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    /**
     * Ends a session (logout).
     *
     * @param token the cookie value
     */
    public void invalidate(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    /**
     * Removes all expired sessions.
     *
     * @return how many were removed
     */
    public int purgeExpired() {
        Instant now = clock.instant();
        int before = sessions.size();
        // OOP[Lambdas and Streams]: lambda predicate passed to removeIf
        sessions.values().removeIf(session -> session.isExpiredAt(now));
        return before - sessions.size();
    }

    /**
     * Counts the stored sessions.
     *
     * @return the number of sessions
     */
    public int size() {
        return sessions.size();
    }

    /**
     * One signed-in browser session. Immutable.
     */
    // OOP[Nested Classes]: public static nested class describing one session
    public static final class Session {
        private final String token;
        private final long userId;
        private final Role role;
        private final Instant createdAt;
        private final Instant expiresAt;

        private Session(String token, long userId, Role role, Instant createdAt, Instant expiresAt) {
            this.token = token;
            this.userId = userId;
            this.role = role;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
        }

        /**
         * Returns the token.
         *
         * @return the token
         */
        public String getToken() {
            return token;
        }

        /**
         * Returns the user id.
         *
         * @return the user id
         */
        public long getUserId() {
            return userId;
        }

        /**
         * Returns the user's role.
         *
         * @return the role
         */
        public Role getRole() {
            return role;
        }

        /**
         * Returns when the session started.
         *
         * @return the start time
         */
        public Instant getCreatedAt() {
            return createdAt;
        }

        /**
         * Returns when the session ends.
         *
         * @return the expiry time
         */
        public Instant getExpiresAt() {
            return expiresAt;
        }

        /**
         * Tells whether the session has ended at a moment.
         *
         * @param moment the moment to test
         * @return {@code true} when expired
         */
        public boolean isExpiredAt(Instant moment) {
            return !moment.isBefore(expiresAt);
        }
    }
}
