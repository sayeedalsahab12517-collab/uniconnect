package com.uniconnect.util;

import com.uniconnect.exception.RateLimitedException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * In-memory limiter that blocks a key (for example IP + e-mail) after too many failed logins.
 */
public class LoginRateLimiter {

    private final Clock clock;
    private final int maxFailures;
    private final Duration window;
    // OOP[Collections]: HashMap of key to a Deque (ArrayDeque) of failure times
    private final Map<String, Deque<Instant>> failures = new HashMap<>();

    /**
     * Creates a limiter with the application defaults and the system clock.
     */
    public LoginRateLimiter() {
        // OOP[Constructors]: this(...) chaining supplies the default settings
        this(Clock.systemUTC(), Constants.LOGIN_MAX_FAILURES, Constants.LOGIN_WINDOW);
    }

    /**
     * Creates a limiter with explicit settings.
     *
     * @param clock       time source (inject a fixed clock in tests)
     * @param maxFailures failures allowed inside the window
     * @param window      length of the window
     */
    public LoginRateLimiter(Clock clock, int maxFailures, Duration window) {
        this.clock = clock;
        this.maxFailures = maxFailures;
        this.window = window;
    }

    /**
     * Builds the limiter key from client address and e-mail.
     *
     * @param ip    client address
     * @param email e-mail typed in the form
     * @return the key
     */
    public static String keyFor(String ip, String email) {
        return ip + "|" + (email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Throws when the key has used up its failed attempts.
     *
     * @param key the limiter key
     * @throws RateLimitedException when blocked
     */
    // OOP[Multithreading]: synchronized methods make the failure map safe for concurrent requests
    public synchronized void checkAllowed(String key) {
        Deque<Instant> recent = prune(key);
        if (recent.size() >= maxFailures) {
            Instant unblockAt = recent.peekFirst().plus(window);
            long seconds = Math.max(1, Duration.between(clock.instant(), unblockAt).getSeconds());
            throw new RateLimitedException(seconds);
        }
    }

    /**
     * Remembers one failed login.
     *
     * @param key the limiter key
     */
    public synchronized void recordFailure(String key) {
        prune(key).addLast(clock.instant());
    }

    /**
     * Forgets all failures of a key after a successful login.
     *
     * @param key the limiter key
     */
    public synchronized void recordSuccess(String key) {
        failures.remove(key);
    }

    private Deque<Instant> prune(String key) {
        Deque<Instant> recent = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant cutoff = clock.instant().minus(window);
        while (!recent.isEmpty() && recent.peekFirst().isBefore(cutoff)) {
            recent.pollFirst();
        }
        return recent;
    }
}
