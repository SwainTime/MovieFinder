package io.github.swaintime.moviefinder.tmdb;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties (prefix = "tmdb")
@Validated
public record TmdbProperties(
    @NotBlank String baseUrl,
    @NotBlank String imageBaseUrl,
    @NotBlank String posterSize,
    @NotBlank String apiToken,
    @NotNull Duration connectionTimeout,
    @NotNull Duration readTimeout
) {}
