package com.smartengineering.backend.ai;

import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.security.AiRateLimiter;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiRateLimiterTest {

    @Test
    void enforcesPerUserLimitAndResetsAfterOneMinute() {
        AtomicReference<Instant> current = new AtomicReference<>(
                Instant.parse("2026-12-28T10:00:00Z")
        );
        Clock mutableClock = new Clock() {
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
                return current.get();
            }
        };

        AiRateLimiter limiter = new AiRateLimiter(3, mutableClock);

        assertDoesNotThrow(() -> limiter.checkAndAcquire(1L));
        assertDoesNotThrow(() -> limiter.checkAndAcquire(1L));
        assertDoesNotThrow(() -> limiter.checkAndAcquire(1L));
        assertThrows(AiRateLimitException.class, () -> limiter.checkAndAcquire(1L));

        // Separate user has independent quota.
        assertDoesNotThrow(() -> limiter.checkAndAcquire(2L));

        // Advance past 60 seconds -> window resets for user 1.
        current.set(current.get().plus(Duration.ofSeconds(61)));
        assertDoesNotThrow(() -> limiter.checkAndAcquire(1L));
    }
}
