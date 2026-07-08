package com.taskflow.ratelimit;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class RateLimiterService {
    private final ConcurrentMap<String, Bucket> authBuckets = new ConcurrentHashMap<>();

    private final int authCapacity;
    private final long authRefillPeriodSeconds;

    public RateLimiterService(@Value("${rate-limit.auth.capacity:10}") int authCapacity, @Value("${rate-limit.auth.refill-period-seconds:60}") long authRefillPeriodSeconds) {
        this.authCapacity = authCapacity;
        this.authRefillPeriodSeconds = authRefillPeriodSeconds;
    }

    public ConsumptionProbe tryConsumeAuth(String ip) {
        Bucket bucket = authBuckets.computeIfAbsent(ip, k -> newBucket(authCapacity, authRefillPeriodSeconds));
        return bucket.tryConsumeAndReturnRemaining(1);
    }

    private Bucket newBucket(int capacity, long refillPeriodSeconds) {
        Bandwidth limit = Bandwidth.classic(
                capacity,
                Refill.greedy(capacity, Duration.ofSeconds(refillPeriodSeconds))
        );
        return Bucket.builder().addLimit(limit).build();
    }

    @Scheduled(fixedRate = 600_000)
    public void evictIdleBuckets() {
        authBuckets.entrySet().removeIf(entry -> entry.getValue().getAvailableTokens() == authCapacity);
    }
}
