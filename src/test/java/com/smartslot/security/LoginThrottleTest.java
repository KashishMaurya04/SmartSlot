package com.smartslot.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoginThrottleTest {

  @Test
  void failureCount_startsAtZero() {
    LoginThrottle throttle = new LoginThrottle();
    assertEquals(0, throttle.failureCount("anyone"));
  }

  @Test
  void recordFailure_incrementsPerUsername() {
    LoginThrottle throttle = new LoginThrottle(fixedClock(), 8, Duration.ofMillis(1));
    throttle.recordFailure("Admin");
    throttle.recordFailure("admin");
    assertEquals(2, throttle.failureCount("ADMIN"));
  }

  @Test
  void recordSuccess_clearsFailures() {
    LoginThrottle throttle = new LoginThrottle(fixedClock(), 8, Duration.ofMillis(1));
    throttle.recordFailure("user");
    throttle.recordSuccess("USER");
    assertEquals(0, throttle.failureCount("user"));
  }

  @Test
  void beforeAttempt_doesNotThrowWhenNoPriorFailures() {
    LoginThrottle throttle = new LoginThrottle(fixedClock(), 8, Duration.ofMillis(50));
    throttle.beforeAttempt("fresh-user");
  }

  private static Clock fixedClock() {
    return Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
  }
}