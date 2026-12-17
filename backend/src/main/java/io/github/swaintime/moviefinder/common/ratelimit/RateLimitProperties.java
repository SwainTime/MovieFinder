package io.github.swaintime.moviefinder.common.ratelimit;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(@Positive int capacity, @NotNull Duration refillPeriod) {
}