package io.github.swaintime.moviefinder.movie.dto;

import java.util.List;

public record MovieSearchResponse(
        List<MovieSummary> results,
        int page,
        int totalPages,
        int totalResults) {

    public MovieSearchResponse {
        results = List.copyOf(results);
    }
}