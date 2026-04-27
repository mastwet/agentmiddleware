package pro.robomaster.aimiddleware.service;

import pro.robomaster.aimiddleware.util.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Central per-endpoint rate limiter using a simple token bucket.
 */
@Service
public class RateLimiterService {
    private final ConcurrentHashMap<String, RateLimiter> limits = new ConcurrentHashMap<>();
    private final int capacity;
    private final long periodMs;

    public RateLimiterService(
            @Value("${rateLimiter.capacity:60}") int capacity,
            @Value("${rateLimiter.periodMs:60000}") long periodMs) {
        this.capacity = capacity;
        this.periodMs = periodMs;
    }

    public boolean tryAcquire(String endpointCode) {
        RateLimiter limiter = limits.computeIfAbsent(endpointCode, k -> new RateLimiter(capacity, periodMs));
        return limiter.tryAcquire(1);
    }
}
