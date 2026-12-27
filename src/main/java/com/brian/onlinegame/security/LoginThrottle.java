package com.brian.onlinegame.security;

import com.brian.onlinegame.entity.Usernames;
import com.brian.onlinegame.exception.TooManyLoginAttemptsException;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Limits how often someone can try to log in, counted by username and IP address together. By username alone, anyone could lock a player
 * out on purpose. By address alone, people who share one would block each other.
 *
 * <p>Counts are kept in memory, so they are lost on restart and are not shared between servers.
 */
@Component
public class LoginThrottle {

    private final LoginThrottleProperties limits;
    private final Clock clock;

    private final LinkedHashMap<AttemptKey, AttemptValue> loginAttempts;

    public LoginThrottle(LoginThrottleProperties limits, Clock clock) {
        this.limits = limits;
        this.clock = clock;

        this.loginAttempts =
                new LinkedHashMap<>(limits.maxEntries(), 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<AttemptKey, AttemptValue> eldest) {
                        return size() > limits.maxEntries();
                    }
                };
    }

    /**
     * Counts an attempt, before its password is checked. Must be safe when many requests call it at once.
     *
     * @throws TooManyLoginAttemptsException if the limit has already been reached
     */
    public synchronized void registerAttempt(String username, String address) {
        AttemptKey key = AttemptKey.get(username, address);
        Instant now = clock.instant();
        AttemptValue currentAttempts = loginAttempts.getOrDefault(key, new AttemptValue(0, now.plus(limits.window())));

        if (!currentAttempts.expiry().isAfter(now)) {
            currentAttempts = new AttemptValue(0, now.plus(limits.window()));
        }

        loginAttempts.put(key, currentAttempts.incremented());

        if (loginAttempts.get(key).attempts() > limits.maxAttempts()) {
            throw new TooManyLoginAttemptsException(Duration.between(now, currentAttempts.expiry()));
        }
    }

    /** Forgets earlier attempts, after a successful login. */
    public synchronized void reset(String username, String address) {
        loginAttempts.remove(AttemptKey.get(username, address));
    }

    /** How many username and address pairs are remembered. Never more than {@code maxEntries}. */
    synchronized int trackedCount() {
        return loginAttempts.size();
    }

    private record AttemptKey(String username, String address) {
        static AttemptKey get(String username, String address) {
            return new AttemptKey(Usernames.normalize(username), address);
        }
    }

    private record AttemptValue(int attempts, Instant expiry) {
        AttemptValue incremented() {
            return new AttemptValue(attempts + 1, expiry);
        }
    }
}
