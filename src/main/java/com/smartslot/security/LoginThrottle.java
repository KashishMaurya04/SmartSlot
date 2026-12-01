package com.smartslot.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Process-local progressive login delay. Not distributed or persistent brute-force protection.
 */
public final class LoginThrottle {

    private final ConcurrentMap<String, AttemptState> attempts = new ConcurrentHashMap<>();
    private final Clock clock;
    private final int maxTrackedFailures;
    private final Duration baseDelay;

    public LoginThrottle() {
        this(Clock.systemUTC(), 8, Duration.ofMillis(400));
    }

    public LoginThrottle(Clock clock, int maxTrackedFailures, Duration baseDelay) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.maxTrackedFailures = Math.max(1, maxTrackedFailures);
        this.baseDelay = Objects.requireNonNull(baseDelay, "baseDelay");
    }

    public void beforeAttempt(String username) {
        String key = normalize(username);
        AttemptState state = attempts.get(key);
        if (state == null) {
            return;
        }
        Instant now = clock.instant();
        if (state.blockedUntil != null && now.isBefore(state.blockedUntil)) {
            long millis = Duration.between(now, state.blockedUntil).toMillis();
            sleepQuietly(Math.min(millis, 5_000L));
        }
    }

    public void recordFailure(String username) {
        String key = normalize(username);
        attempts.compute(key, (k, existing) -> {
            int failures = existing == null ? 1 : Math.min(existing.failures + 1, maxTrackedFailures);
            long multiplier = 1L << Math.min(failures - 1, 4);
            Instant blockedUntil = clock.instant().plus(baseDelay.multipliedBy(multiplier));
            return new AttemptState(failures, blockedUntil);
        });
    }

    public void recordSuccess(String username) {
        attempts.remove(normalize(username));
    }

    public int failureCount(String username) {
        AttemptState state = attempts.get(normalize(username));
        return state == null ? 0 : state.failures;
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private static void sleepQuietly(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private record AttemptState(int failures, Instant blockedUntil) {
    }
}
