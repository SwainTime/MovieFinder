package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.movie.dto.MovieSummary;
import io.github.swaintime.moviefinder.tmdb.TmdbProperties;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieResult;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class MovieMapper {
    private final TmdbProperties properties;

    public MovieMapper(TmdbProperties properties) {
        this.properties = properties;
    }

    public MovieSearchResponse toSearchResponse(TmdbSearchResponse response, Map<Integer, String> genreNames) {
        List<MovieSummary> results = response.results() == null
                ? List.of()
                : response.results().stream()
                .map(movie -> toSummary(movie, genreNames))
                .toList();

        int totalResults = response.totalResults();
        int totalPages = 0;
        if(totalResults != 0) {
            totalPages = response.totalPages();
        }

        return new MovieSearchResponse(results, response.page(), totalPages, totalResults);
    }

    MovieSummary toSummary(TmdbMovieResult movie, Map<Integer, String> genreNames) {
        int voteCount = movie.voteCount() == null ? 0 : movie.voteCount();

        return new MovieSummary(
                movie.id(),
                movie.title(),
                parseDate(movie.releaseDate()),
                blankToNull(movie.overview()),
                posterUrl(movie.posterPath()),
                rating(movie.voteAverage(), voteCount),
                voteCount,
                genreNamesFor(movie.genreIds(), genreNames));
    }

    private static Double rating(Double voteAverage, int voteCount) {
        if (voteAverage == null || voteCount == 0) {
            return null;
        }
        return Math.round(voteAverage * 10) / 10.0; // round to one decimal for easier reading
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static LocalDate parseDate(String value) {
        String date = blankToNull(value);
        if (date == null) {
            return null;
        }
        try {
            return LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String posterUrl(String posterPath) {
        String path = blankToNull(posterPath);
        if (path == null) {
            return null;
        }
        return properties.imageBaseUrl() + "/" + properties.posterSize() + path;
    }

    private static List<String> genreNamesFor(List<Integer> genreIds, Map<Integer, String> genreNames) {
        if (genreIds == null) {
            return List.of();
        }
        return genreIds.stream()
                .map(genreNames::get)
                .filter(Objects::nonNull)
                .toList();
    }
}
