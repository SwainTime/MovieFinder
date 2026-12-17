package io.github.swaintime.moviefinder.common.ratelimit;

import java.io.IOException;
import java.util.function.LongSupplier;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.swaintime.moviefinder.common.error.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final LongSupplier clock;
    private final Cache<String, TokenBucket> buckets;

    public RateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper, LongSupplier clock) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.refillPeriod())
                .maximumSize(100000)
                .build();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long now = clock.getAsLong();
        TokenBucket bucket = buckets.get(request.getRemoteAddr(),
                ip -> new TokenBucket(properties.capacity(), properties.refillPeriod(), now));

        if (bucket.consumeToken(now)) {
            chain.doFilter(request, response);
            return;
        }
        reject(request, response, Math.max(1, bucket.secondsUntilNextToken(now)));
    }

    private void reject(HttpServletRequest request, HttpServletResponse response, long retryAfterSeconds)
            throws IOException {
        HttpStatus status = HttpStatus.TOO_MANY_REQUESTS;
        response.setStatus(status.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ApiError.of(status,
                "Too many requests. Please try again in " + retryAfterSeconds + " seconds.",
                request.getRequestURI()));
    }
}