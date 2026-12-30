package com.kishore.findit.security;

import com.kishore.findit.exception.TooManyAttemptsException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stops password guessing ("brute force") by counting failed logins per email.
 *
 * Rule: after max-attempts wrong passwords in a row, that email cannot log in
 * for lock-minutes - even with the correct password. A successful login
 * resets the count.
 *
 * The counts are kept in memory, so they reset when the backend restarts.
 * That is fine for one server; several servers would share them in Redis
 * or the database.
 */
@Service
public class LoginAttemptService {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxAttempts;
    private final Duration lockDuration;
    private final Clock clock;
    private final Map<String, Attempts> attemptsByEmail = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService(
            @Value("${app.security.login.max-attempts:5}") int maxAttempts,
            @Value("${app.security.login.lock-minutes:15}") long lockMinutes) {
        this(maxAttempts, Duration.ofMinutes(lockMinutes), Clock.systemUTC());
    }

    /** Used by unit tests, which pass a clock they can move forward. */
    public LoginAttemptService(int maxAttempts, Duration lockDuration, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.lockDuration = lockDuration;
        this.clock = clock;
    }

    /** Call before checking the password. Throws if the email is currently locked. */
    public void assertNotLocked(String email) {
        Attempts attempts = attemptsByEmail.get(key(email));
        if (attempts == null || attempts.lockedUntil == null) {
            return;
        }

        Instant now = clock.instant();
        if (now.isBefore(attempts.lockedUntil)) {
            long seconds = Math.max(1, Duration.between(now, attempts.lockedUntil).toSeconds());
            long minutes = (seconds + 59) / 60;
            throw new TooManyAttemptsException(
                    "Too many failed login attempts. Try again in " + minutes
                            + (minutes == 1 ? " minute." : " minutes."),
                    seconds);
        }

        // The lock has expired: start counting again from zero.
        attemptsByEmail.remove(key(email));
    }

    /** Call after a wrong email / password. */
    public void recordFailure(String email) {
        if (attemptsByEmail.size() > CLEANUP_THRESHOLD) {
            removeExpired();
        }

        Instant now = clock.instant();

        attemptsByEmail.compute(key(email), (ignored, current) -> {
            // Old failures are forgotten after the lock duration has passed.
            if (current == null || now.isAfter(current.firstFailure.plus(lockDuration))) {
                current = new Attempts(now);
            }
            current.count++;
            if (current.count >= maxAttempts) {
                current.lockedUntil = now.plus(lockDuration);
            }
            return current;
        });
    }

    /** Call after a successful login. */
    public void recordSuccess(String email) {
        attemptsByEmail.remove(key(email));
    }

    private void removeExpired() {
        Instant now = clock.instant();
        attemptsByEmail.values().removeIf(attempts ->
                now.isAfter(attempts.firstFailure.plus(lockDuration))
                        && (attempts.lockedUntil == null || now.isAfter(attempts.lockedUntil)));
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static final class Attempts {
        private final Instant firstFailure;
        private int count;
        private Instant lockedUntil;

        private Attempts(Instant firstFailure) {
            this.firstFailure = firstFailure;
        }
    }
}
