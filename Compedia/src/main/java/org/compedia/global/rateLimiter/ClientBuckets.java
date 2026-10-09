package org.compedia.global.rateLimiter;

import io.github.bucket4j.Bucket;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One token bucket per client key (usually the remote address), so one noisy client
 * can't use up the limit of everybody else.
 */
final class ClientBuckets {
    private static final int MAX_CLIENTS = 10_000;

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final int capacity;
    private final Duration window;

    ClientBuckets(int capacity, long windowMs) {
        this.capacity = capacity;
        this.window = Duration.ofMillis(windowMs);
    }

    Bucket forClient(String clientKey) {
        if (buckets.size() > MAX_CLIENTS) {
            buckets.clear(); // crude bound on memory; clients just get a fresh bucket
        }
        return buckets.computeIfAbsent(
            clientKey == null ? "unknown" : clientKey,
            key -> Bucket.builder()
                .addLimit(limit -> limit.capacity(capacity).refillGreedy(capacity, window))
                .build()
        );
    }
}
