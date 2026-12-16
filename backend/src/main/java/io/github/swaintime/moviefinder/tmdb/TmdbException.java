package io.github.swaintime.moviefinder.tmdb;

public class TmdbException extends RuntimeException{
    public enum Reason {
        TIMEOUT,
        RATE_LIMITED,
        AUTHENTICATION_FAILED,
        UNAVAILABLE
    }

    private final Reason reason;

    public TmdbException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
