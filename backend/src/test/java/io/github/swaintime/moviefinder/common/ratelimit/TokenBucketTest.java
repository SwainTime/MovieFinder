package io.github.swaintime.moviefinder.common.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenBucketTest {

    private static final long SECOND = 1000000000L;

    private final TokenBucket bucket = new TokenBucket(60, Duration.ofMinutes(1), 0);

    @Test
    void allowsABurstUpToCapacity() {
        for (int i = 0; i < 60; i++) {
            assertTrue(bucket.consumeToken(0));
        }
    }

    @Test
    void rejectsWhenEmpty() {
        for(int i = 0; i < 60; i++)
            bucket.consumeToken(0);

        assertFalse(bucket.consumeToken(SECOND - 1));
    }

    @Test
    void refillsOverTime() {
        for(int i = 0; i < 60; i++)
            bucket.consumeToken(0);

        assertFalse(bucket.consumeToken(SECOND - 1));
        assertTrue(bucket.consumeToken(SECOND));
        assertFalse(bucket.consumeToken(SECOND));
    }

    @Test
    void neverRefillsBeyondCapacity() {
        for(int i = 0; i < 60; i++)
            bucket.consumeToken(0);

        long muchLater = 3600 * SECOND;
        for (int i = 0; i < 60; i++) {
            assertTrue(bucket.consumeToken(muchLater));
        }
        assertFalse(bucket.consumeToken(muchLater));
    }

    @Test
    void reportsSecondsUntilNextToken() {
        assertThat(bucket.secondsUntilNextToken(0)).isZero();

        for(int i = 0; i < 60; i++)
            bucket.consumeToken(0);

        assertTrue(bucket.secondsUntilNextToken(1) == 1);
    }
}