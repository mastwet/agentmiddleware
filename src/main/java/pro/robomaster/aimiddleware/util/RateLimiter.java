package pro.robomaster.aimiddleware.util;

/**
 * Simple token bucket rate limiter per key.
 */
public class RateLimiter {
    private final int capacity;
    private final long periodMs;
    private int tokens;
    private long lastRefillTs;

    public RateLimiter(int capacity, long periodMs) {
        this.capacity = capacity;
        this.periodMs = periodMs;
        this.tokens = capacity;
        this.lastRefillTs = System.currentTimeMillis();
    }

    public synchronized boolean tryAcquire(int permits) {
        long now = System.currentTimeMillis();
        long elapsed = now - lastRefillTs;
        if (elapsed > 0) {
            long newTokens = (elapsed * capacity) / periodMs; // fractional tokens discarded
            if (newTokens > 0) {
                tokens = (int) Math.min(capacity, tokens + newTokens);
                lastRefillTs = now;
            }
        }
        if (tokens >= permits) {
            tokens -= permits;
            return true;
        }
        return false;
    }
}
