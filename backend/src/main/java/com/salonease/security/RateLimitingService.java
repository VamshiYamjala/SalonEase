package com.salonease.security;

import com.salonease.exception.TooManyRequestsException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitingService {

    private final ConcurrentHashMap<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public void checkAllowed(String action, String key, int maxRequests, Duration window) {
        String bucketKey = action + ":" + (key == null ? "anonymous" : key.toLowerCase().trim());
        Instant now = Instant.now();
        Instant cutoff = now.minus(window);

        Deque<Instant> timestamps = buckets.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequests) {
                throw new TooManyRequestsException(
                        "Too many attempts. Please wait a few minutes before trying again.");
            }
            timestamps.addLast(now);
        }
    }

    public void clearAll() {
        buckets.clear();
    }
}
