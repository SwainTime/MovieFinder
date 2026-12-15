package io.github.swaintime.moviefinder.tmdb;

import io.github.swaintime.moviefinder.tmdb.response.TmdbGenreListResponse;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

@Component
public class TmdbClient {
    private final RestClient restClient;
    public TmdbClient(RestClient tmdbRestClient) {
        this.restClient = tmdbRestClient;
    }

    public TmdbSearchResponse searchMovies(String query, Integer page, Integer year) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search/movie")
                        .queryParam("query", "{query}")
                        .queryParam("page", page)
                        .queryParam("include_adult", false)
                        .queryParamIfPresent("primary_release_year", Optional.ofNullable(year))
                        .build(query))
                .retrieve()
                .body(TmdbSearchResponse.class);
    }

    public TmdbGenreListResponse getGenres() {
        return restClient.get()
                .uri("/genre/movie/list")
                .retrieve()
                .body(TmdbGenreListResponse.class);
    }


}
