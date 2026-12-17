package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.movie.dto.MovieSummary;
import io.github.swaintime.moviefinder.tmdb.TmdbProperties;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenre;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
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

        return new MovieSearchResponse(results, response.page(), totalPages, totalResults, false);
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

    public MovieDetails toDetails(TmdbMovieDetails movie) {
        int voteCount = movie.voteCount() == null ? 0 : movie.voteCount();

        return new MovieDetails(
                movie.id(),
                movie.title(),
                blankToNull(movie.originalTitle()),
                parseDate(movie.releaseDate()),
                blankToNull(movie.overview()),
                posterUrl(movie.posterPath()),
                rating(movie.voteAverage(), voteCount),
                voteCount,
                genreNamesOf(movie.genres()),
                runtime(movie.runtime()),
                blankToNull(movie.tagline()),
                blankToNull(movie.imdbId()));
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

    private static Integer runtime(Integer minutes) {
        return minutes == null || minutes <= 0 ? null : minutes;
    }

    private static List<String> genreNamesOf(List<TmdbGenre> genres) {
        if (genres == null) {
            return List.of();
        }
        return genres.stream()
                .map(TmdbGenre::name)
                .filter(Objects::nonNull)
                .toList();
    }
}
