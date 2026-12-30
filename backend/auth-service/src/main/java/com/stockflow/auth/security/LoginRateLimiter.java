package com.stockflow.auth.security;

import com.stockflow.auth.config.AuthProperties;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bounded per-key (email + client IP) fixed-window rate limiter for login attempts.
 * Single-instance safety layer complementing API Gateway Redis rate limiting.
 */
@Component
public class LoginRateLimiter {

    private final int maxAttempts;
    private final long windowSeconds;
    private final Map<String, WindowBucket> buckets = new ConcurrentHashMap<>();

    public LoginRateLimiter(AuthProperties properties) {
        this.maxAttempts = Math.max(1, properties.rateLimit().maxAttempts());
        this.windowSeconds = Math.max(10, properties.rateLimit().windowSeconds());
    }

    public boolean tryAcquire(String key) {
        long nowEpoch = Instant.now().getEpochSecond();
        WindowBucket bucket = buckets.compute(key, (k, existing) -> {
            if (existing == null || nowEpoch - existing.windowStartEpoch() >= windowSeconds) {
                return new WindowBucket(nowEpoch, 1);
            }
            return new WindowBucket(existing.windowStartEpoch(), existing.attempts() + 1);
        });
        return bucket.attempts() <= maxAttempts;
    }

    public void reset(String key) {
        buckets.remove(key);
    }

    private record WindowBucket(long windowStartEpoch, int attempts) {
    }
}
