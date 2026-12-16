package io.github.swaintime.moviefinder.common;

import java.time.Duration;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.github.benmanes.caffeine.cache.Caffeine;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String TMDB_SEARCH = "tmdbSearch";
    public static final String TMDB_MOVIE_DETAILS = "tmdbMovieDetails";
    public static final String TMDB_GENRES = "tmdbGenres";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.registerCustomCache(TMDB_SEARCH, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(10))
                .maximumSize(1_000)
                .build());
        manager.registerCustomCache(TMDB_MOVIE_DETAILS, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(1))
                .maximumSize(1_000)
                .build());
        manager.registerCustomCache(TMDB_GENRES, Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(24))
                .maximumSize(1)
                .build());
        return manager;
    }
}