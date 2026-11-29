package com.shopstack.order.resilience;

import com.shopstack.common.error.TooManyRequestsException;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.stereotype.Service;

/** Per-user rate limiting on order creation. In-memory per instance: see docs for the Redis-backed variant. */
@Service
public class RateLimiterService {

    private final RateLimiterRegistry registry;

    public RateLimiterService(RateLimiterRegistry registry) {
        this.registry = registry;
    }

    public void checkOrderCreation(long userId) {
        RateLimiter limiter = registry.rateLimiter("orders-user-" + userId);
        if (!limiter.acquirePermission()) {
            throw new TooManyRequestsException(
                    "rate limit exceeded for user " + userId + ": max 5 orders per 10 seconds");
        }
    }
}
