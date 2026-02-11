package com.urlshortener.security.ratelimit;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory rate limiter using sliding window algorithm.
 * For production, use Redis-based implementation.
 */
public class SlidingWindowRateLimiter {
    
    private final Map<String, WindowState> windows = new ConcurrentHashMap<>();
    private final int maxRequests;
    private final Duration windowSize;
    
    public SlidingWindowRateLimiter(int maxRequests, Duration windowSize) {
        this.maxRequests = maxRequests;
        this.windowSize = windowSize;
    }
    
    /**
     * Check if request is allowed for the given key.
     */
    public RateLimitResult checkLimit(String key) {
        Instant now = Instant.now();
        WindowState state = windows.compute(key, (k, existing) -> {
            if (existing == null || isWindowExpired(existing, now)) {
                return new WindowState(now, new AtomicLong(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });
        
        long count = state.count.get();
        boolean allowed = count <= maxRequests;
        long remaining = Math.max(0, maxRequests - count);
        Duration retryAfter = allowed ? Duration.ZERO : 
            Duration.between(now, state.windowStart.plus(windowSize));
        
        return new RateLimitResult(allowed, remaining, retryAfter);
    }
    
    /**
     * Get current usage for a key without incrementing.
     */
    public long getCurrentUsage(String key) {
        WindowState state = windows.get(key);
        if (state == null || isWindowExpired(state, Instant.now())) {
            return 0;
        }
        return state.count.get();
    }
    
    /**
     * Reset limit for a key.
     */
    public void reset(String key) {
        windows.remove(key);
    }
    
    private boolean isWindowExpired(WindowState state, Instant now) {
        return state.windowStart.plus(windowSize).isBefore(now);
    }
    
    private record WindowState(Instant windowStart, AtomicLong count) {}
    
    public record RateLimitResult(
        boolean allowed,
        long remaining,
        Duration retryAfter
    ) {
        public long retryAfterSeconds() {
            return retryAfter.toSeconds();
        }
    }
    
    /**
     * Factory method for common rate limit configurations.
     */
    public static SlidingWindowRateLimiter perMinute(int maxRequests) {
        return new SlidingWindowRateLimiter(maxRequests, Duration.ofMinutes(1));
    }
    
    public static SlidingWindowRateLimiter perHour(int maxRequests) {
        return new SlidingWindowRateLimiter(maxRequests, Duration.ofHours(1));
    }
    
    public static SlidingWindowRateLimiter perDay(int maxRequests) {
        return new SlidingWindowRateLimiter(maxRequests, Duration.ofDays(1));
    }
}
