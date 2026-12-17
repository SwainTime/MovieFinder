package io.github.swaintime.moviefinder.common.ratelimit;

import java.time.Duration;

final class TokenBucket {

    private final double capacity;
    private final double tokensPerTime;
    private double tokens;
    private long lastRefillTime;

    TokenBucket(int capacity, Duration refillPeriod, long time) {
        this.capacity = capacity;
        this.tokensPerTime = capacity / (double) refillPeriod.toNanos();
        this.tokens = capacity;
        this.lastRefillTime = time;
    }

    synchronized boolean consumeToken(long nowTime) {
        refill(nowTime);
        if (tokens >= 1) {
            tokens -= 1;
            return true;
        }
        return false;
    }

    synchronized long secondsUntilNextToken(long nowTime) {
        refill(nowTime);
        if (tokens >= 1) {
            return 0;
        }
        double timeUntilNextToken = (1 - tokens) / tokensPerTime;
        return (long) Math.ceil(timeUntilNextToken / 1000000000);
    }

    private void refill(long nowTime) {
        long elapsed = nowTime - lastRefillTime;
        if (elapsed > 0) {
            tokens = Math.min(capacity, tokens + elapsed * tokensPerTime);
            lastRefillTime = nowTime;
        }
    }
}