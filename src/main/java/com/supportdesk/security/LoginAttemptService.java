package com.supportdesk.security;

import com.supportdesk.common.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Account lockout against password guessing: after N failed sign-ins for the same email from the same
 * address, further attempts are refused for a while (even with the right password).
 * State is kept in memory, which is fine for a single server. With several servers, move it to Redis or the database.
 */
@Service
public class LoginAttemptService {

    private static final class Attempt {
        int failures;
        long windowStart;
        long lockedUntil;
    }

    private final ConcurrentHashMap<String, Attempt> attempts = new ConcurrentHashMap<>();
    private final int maxFailures;
    private final long lockoutMillis;

    public LoginAttemptService(
            @Value("${supportdesk.security.login.max-failed-attempts:5}") int maxFailures,
            @Value("${supportdesk.security.login.lockout-minutes:15}") int lockoutMinutes) {
        this.maxFailures = maxFailures;
        this.lockoutMillis = lockoutMinutes * 60_000L;
    }

    /** Call BEFORE checking the password. */
    public void assertNotLocked(String key) {
        Attempt attempt = attempts.get(key);
        long now = System.currentTimeMillis();
        if (attempt != null && attempt.lockedUntil > now) {
            long minutes = Math.max(1, (attempt.lockedUntil - now + 59_999) / 60_000);
            throw new TooManyRequestsException(
                    "Too many failed sign-in attempts. Please try again in " + minutes + " minute(s).");
        }
    }

    public void recordFailure(String key) {
        long now = System.currentTimeMillis();
        attempts.compute(key, (k, existing) -> {
            Attempt attempt = existing;
            boolean expired = attempt == null
                    || (attempt.lockedUntil != 0 && attempt.lockedUntil <= now)
                    || (attempt.lockedUntil == 0 && now - attempt.windowStart > lockoutMillis);
            if (expired) {
                attempt = new Attempt();
                attempt.windowStart = now;
            }
            attempt.failures++;
            if (attempt.failures >= maxFailures) {
                attempt.lockedUntil = now + lockoutMillis;
            }
            return attempt;
        });
        if (attempts.size() > 10_000) {
            attempts.entrySet().removeIf(e -> e.getValue().lockedUntil < now
                    && now - e.getValue().windowStart > lockoutMillis);
        }
    }

    public void reset(String key) {
        attempts.remove(key);
    }
}
