package io.github.swaintime.moviefinder.common.error;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import io.github.swaintime.moviefinder.movie.MovieNotFoundException;
import io.github.swaintime.moviefinder.tmdb.TmdbException;
import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 4xx: the client sent something wrong

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> handleValidation(HandlerMethodValidationException e, HttpServletRequest request) {
        List<String> problems = new ArrayList<>();

        for(ParameterValidationResult result : e.getParameterValidationResults()) {
            String parameter = result.getMethodParameter().getParameterName();

            for(MessageSourceResolvable error: result.getResolvableErrors()) {
                problems.add(parameter + ": " + error.getDefaultMessage());
            }
        }

        return respond(HttpStatus.BAD_REQUEST, String.join(": ", problems), request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ApiError> handleMissingParameter(MissingServletRequestParameterException e, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Missing required parameter '" + e.getParameterName() + "'", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + e.getName() + "'", request);
    }

    @ExceptionHandler(MovieNotFoundException.class)
    ResponseEntity<ApiError> handleMovieNotFound(MovieNotFoundException e, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> handleUnknownPath(HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, "No endpoint found for this path", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, "Method " + e.getMethod() + " is not supported for this path", request);
    }

    // 5xx: something failed on our side

    @ExceptionHandler(TmdbException.class)
        ResponseEntity<ApiError> handleTmdb(TmdbException e, HttpServletRequest request) {
        TmdbException.Reason reason = e.reason();

        if (reason == TmdbException.Reason.TIMEOUT) {
            log.warn("TMDB timed out: {}", e.getMessage(), e);
            return respond(HttpStatus.GATEWAY_TIMEOUT,
                    "The movie service did not respond in time. Please try again later.", request);
        }

        if (reason == TmdbException.Reason.RATE_LIMITED) {
            log.warn("TMDB rate limit reached", e);
            return respond(HttpStatus.SERVICE_UNAVAILABLE,
                    "The movie service is busy. Please try again in a moment.", request);
        }

        if (reason == TmdbException.Reason.UNAVAILABLE) {
            log.warn("TMDB unavailable: {}", e.getMessage(), e);
            return respond(HttpStatus.BAD_GATEWAY,
                    "The movie service is currently unavailable. Please try again later.", request);
        }

        log.error("TMDB rejected the API token - check the TMDB_API_TOKEN configuration", e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.", request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception e, HttpServletRequest request) {
        log.error("Unexpected error on {}", request.getRequestURI(), e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.", request);
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ApiError.of(status, message, request.getRequestURI()));
    }
}