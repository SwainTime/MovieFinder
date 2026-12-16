package io.github.swaintime.moviefinder.tmdb;

import io.github.swaintime.moviefinder.common.CacheConfig;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenreListResponse;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpTimeoutException;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class TmdbClient {
    private final RestClient restClient;
    public TmdbClient(RestClient tmdbRestClient) {
        this.restClient = tmdbRestClient;
    }

    @Cacheable(cacheNames = CacheConfig.TMDB_SEARCH, sync = true)
    public TmdbSearchResponse searchMovies(String query, Integer page, Integer year) {
        return execute(() -> restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search/movie")
                        .queryParam("query", "{query}")
                        .queryParam("page", page)
                        .queryParam("include_adult", false)
                        .queryParamIfPresent("primary_release_year", Optional.ofNullable(year))
                        .build(query))
                .retrieve()
                .body(TmdbSearchResponse.class));
    }

    @Cacheable(cacheNames = CacheConfig.TMDB_GENRES, sync = true)
    public TmdbGenreListResponse getGenres() {
        return execute(() -> restClient.get()
                .uri("/genre/movie/list")
                .retrieve()
                .body(TmdbGenreListResponse.class));
    }

    @Cacheable(cacheNames = CacheConfig.TMDB_MOVIE_DETAILS, unless = "#result == null")
    public Optional<TmdbMovieDetails> getMovieDetails(long id) {
       return execute(() -> {
           try {
            return Optional.ofNullable(restClient.get()
                    .uri("/movie/{id}", id)
                    .retrieve()
                    .body(TmdbMovieDetails.class));
           } catch (HttpClientErrorException.NotFound e) {
                return Optional.empty();
           }
       });
    }

    private static <T> T execute(Supplier<T> call) {
        try {
            return call.get();
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new TmdbException(TmdbException.Reason.AUTHENTICATION_FAILED, "TMDB rejected the API token", e);
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw new TmdbException(TmdbException.Reason.RATE_LIMITED, "TMDB rate limit reached", e);
        } catch (ResourceAccessException e) {
            TmdbException.Reason reason = e.getCause() instanceof HttpTimeoutException
                    ? TmdbException.Reason.TIMEOUT
                    : TmdbException.Reason.UNAVAILABLE;
            throw new TmdbException(reason, "Could not reach TMDB", e);
        } catch (RestClientException e) {
            throw new TmdbException(TmdbException.Reason.UNAVAILABLE, "TMDB request failed", e);
        }
    }
}
