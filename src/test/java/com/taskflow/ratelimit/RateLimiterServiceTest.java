package com.taskflow.ratelimit;

import io.github.bucket4j.ConsumptionProbe;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class RateLimiterServiceTest {

    @Test
    void allowsUpToCapacityThenRejects() {
        RateLimiterService service = new RateLimiterService(3, 60);
        assertThat(service.tryConsumeAuth("1.2.3.4").isConsumed()).isTrue();
        assertThat(service.tryConsumeAuth("1.2.3.4").isConsumed()).isTrue();
        assertThat(service.tryConsumeAuth("1.2.3.4").isConsumed()).isTrue();

        ConsumptionProbe fourth = service.tryConsumeAuth("1.2.3.4");
        assertThat(fourth.isConsumed()).isFalse();
    }

    @Test
    void tracksDifferentIpsIndependently() {
        RateLimiterService service = new RateLimiterService(1, 60);

        assertThat(service.tryConsumeAuth("1.1.1.1").isConsumed()).isTrue();
        assertThat(service.tryConsumeAuth("2.2.2.2").isConsumed()).isTrue();
        assertThat(service.tryConsumeAuth("1.1.1.1").isConsumed()).isFalse();
    }

    @Test
    void evictsOnlyFullyRefilledBuckets() {
        RateLimiterService service = new RateLimiterService(2, 60);

        service.tryConsumeAuth("3.3.3.3");
        service.evictIdleBuckets();

        assertThat(service.tryConsumeAuth("3.3.3.3").isConsumed()).isTrue();
        ConsumptionProbe third = service.tryConsumeAuth("3.3.3.3");
        assertThat(third.isConsumed()).isFalse();
    }
}