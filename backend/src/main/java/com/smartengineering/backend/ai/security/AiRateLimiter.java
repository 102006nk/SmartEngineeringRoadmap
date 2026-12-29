package com.smartengineering.backend.ai.security;

import com.smartengineering.backend.ai.client.GeminiExceptions.AiRateLimitException;
import com.smartengineering.backend.ai.config.GeminiProperties;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Profile("!roadmap")
public class AiRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int maxRequestsPerMinute;
    private final Clock clock;
    private final ConcurrentHashMap<Long, Deque<Instant>> requestTimestamps =
            new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public AiRateLimiter(GeminiProperties properties) {
        this(properties.getRateLimitPerMinute(), Clock.systemUTC());
    }

    public AiRateLimiter(int maxRequestsPerMinute, Clock clock) {
        this.maxRequestsPerMinute = Math.max(1, maxRequestsPerMinute);
        this.clock = clock;
    }

    public void checkAndAcquire(long userId) {
        Instant now = clock.instant();
        Instant cutoff = now.minus(WINDOW);
        Deque<Instant> timestamps = requestTimestamps.computeIfAbsent(
                userId,
                ignored -> new ArrayDeque<>()
        );
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
                timestamps.removeFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                throw new AiRateLimitException(
                        "AI request limit reached (" + maxRequestsPerMinute
                                + " requests per minute). Please wait a moment and try again."
                );
            }
            timestamps.addLast(now);
        }
    }
}
