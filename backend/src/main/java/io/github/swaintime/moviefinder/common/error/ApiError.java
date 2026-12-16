package io.github.swaintime.moviefinder.common.error;

import java.time.Instant;

import org.springframework.http.HttpStatus;

public record ApiError(
        int status,
        String error,
        String message,
        String path,
        Instant timestamp) {

    public static ApiError of(HttpStatus status, String message, String path) {
        return new ApiError(status.value(), status.getReasonPhrase(), message, path, Instant.now());
    }
}