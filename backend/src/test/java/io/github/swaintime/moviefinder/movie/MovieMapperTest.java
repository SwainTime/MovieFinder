package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.movie.dto.MovieSummary;
import io.github.swaintime.moviefinder.tmdb.TmdbProperties;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenre;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieResult;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class MovieMapperTest {
    private static final Map<Integer, String> GENRES = Map.of(28, "Action", 80, "Crime");

    private final MovieMapper mapper = new MovieMapper(new TmdbProperties(
            "https://api.test/3",
            "https://image.test/t/p",
            "w500",
            "test-token",
            Duration.ofSeconds(2),
            Duration.ofSeconds(5)));

    @Test
    void mapsCompleteMovie() {
        TmdbMovieResult movie = movie("A dark story.", "2008-07-16", "/poster.jpg", 8.46, 30000, List.of(28, 80));

        MovieSummary summary = mapper.toSummary(movie, GENRES);

        assertThat(summary.id()).isEqualTo(155);
        assertThat(summary.title()).isEqualTo("The Dark Knight");
        assertThat(summary.overview()).isEqualTo("A dark story.");
        assertThat(summary.releaseDate()).isEqualTo(LocalDate.of(2008, 7, 16));
        assertThat(summary.posterUrl()).isEqualTo("https://image.test/t/p/w500/poster.jpg");
        assertThat(summary.rating()).isEqualTo(8.5);
        assertThat(summary.voteCount()).isEqualTo(30000);
        assertThat(summary.genres()).containsExactly("Action", "Crime");
    }

    @Test
    void emptyStringsAndNull() {
        TmdbMovieResult movie = movie("", "", null, 7.0, 10, List.of());

        MovieSummary summary = mapper.toSummary(movie, GENRES);

        assertThat(summary.overview()).isNull();
        assertThat(summary.releaseDate()).isNull();
        assertThat(summary.posterUrl()).isNull();
    }

    @Test
    void blankOverviewBecomesNull() {
        TmdbMovieResult movie = movie("   ", "2008-07-16", "/poster.jpg", 7.0, 10, List.of());

        assertThat(mapper.toSummary(movie, GENRES).overview()).isNull();
    }

    @Test
    void invalidReleaseDateBecomesNull() {
        TmdbMovieResult movie = movie("Story.", "2008-13-45", "/poster.jpg", 7.0, 10, List.of());

        assertThat(mapper.toSummary(movie, GENRES).releaseDate()).isNull();
    }

    @Test
    void ratingIsNullWhenNoVotes() {
        TmdbMovieResult movie = movie("Story.", "2008-07-16", "/poster.jpg", 0.0, 0, List.of());

        MovieSummary summary = mapper.toSummary(movie, GENRES);

        assertThat(summary.rating()).isNull();
        assertThat(summary.voteCount()).isZero();
    }

    @Test
    void missingVoteCountIsZero() {
        TmdbMovieResult movie = movie("Story.", "2008-07-16", "/poster.jpg", 7.0, null, List.of());

        MovieSummary summary = mapper.toSummary(movie, GENRES);

        assertThat(summary.voteCount()).isZero();
        assertThat(summary.rating()).isNull();
    }

    @Test
    void unknownGenreIdsAreSkipped() {
        TmdbMovieResult movie = movie("Story.", "2008-07-16", "/poster.jpg", 7.0, 10, List.of(28, 9999));

        assertThat(mapper.toSummary(movie, GENRES).genres()).containsExactly("Action");
    }

    @Test
    void missingGenreIdsGiveEmptyList() {
        TmdbMovieResult movie = movie("Story.", "2008-07-16", "/poster.jpg", 7.0, 10, null);

        assertThat(mapper.toSummary(movie, GENRES).genres()).isEmpty();
    }

    @Test
    void mapsSearchResponseWithPagination() {
        TmdbSearchResponse response = new TmdbSearchResponse(
                2,
                List.of(movie("Story.", "2008-07-16", "/poster.jpg", 7.0, 10, List.of(28))),
                5,
                90);

        MovieSearchResponse result = mapper.toSearchResponse(response, GENRES);

        assertThat(result.results()).hasSize(1);
        assertThat(result.page()).isEqualTo(2);
        assertThat(result.totalPages()).isEqualTo(5);
        assertThat(result.totalResults()).isEqualTo(90);
    }

    @Test
    void emptySearchHasZeroPages() {
        TmdbSearchResponse response = new TmdbSearchResponse(1, List.of(), 1, 0);

        MovieSearchResponse result = mapper.toSearchResponse(response, GENRES);

        assertThat(result.results()).isEmpty();
        assertThat(result.totalPages()).isZero();
    }

    @Test
    void missingResultsListGivesEmptyResults() {
        TmdbSearchResponse response = new TmdbSearchResponse(1, null, 0, 0);

        assertThat(mapper.toSearchResponse(response, GENRES).results()).isEmpty();
    }

    private static TmdbMovieResult movie(String overview, String releaseDate, String posterPath,
                                         Double voteAverage, Integer voteCount, List<Integer> genreIds) {
        return new TmdbMovieResult(155, "The Dark Knight", overview, releaseDate, posterPath,
                voteAverage, voteCount, genreIds);
    }

    @Test
    void mapsMovieDetails() {
        TmdbMovieDetails movie = details(152, "", "/poster.jpg",
                List.of(new TmdbGenre(28, "Action"), new TmdbGenre(80, "Crime")));

        MovieDetails result = mapper.toDetails(movie);

        assertThat(result.id()).isEqualTo(155);
        assertThat(result.originalTitle()).isEqualTo("The Dark Knight");
        assertThat(result.runtime()).isEqualTo(152);
        assertThat(result.genres()).containsExactly("Action", "Crime");
        assertThat(result.posterUrl()).isEqualTo("https://image.test/t/p/w500/poster.jpg");
        assertThat(result.tagline()).isNull();
        assertThat(result.imdbId()).isEqualTo("tt0468569");
    }

    @Test
    void unknownRuntimeBecomesNull() {
        TmdbMovieDetails movie = details(0, "Why so serious?", "/postr.jpg", List.of());

        assertThat(mapper.toDetails(movie).runtime()).isNull();
    }

    @Test
    void missingDetailGenresGiveEmptyList() {
        TmdbMovieDetails movie = details(152, "Why so serious?", "/poste.jpg", null);

        assertThat(mapper.toDetails(movie).genres()).isEmpty();
    }

    private static TmdbMovieDetails details(Integer runtime, String tagline, String posterPath, List<TmdbGenre> genres) {
        return new TmdbMovieDetails(155, "The Dark Knight", "A dark story.", "2008-07-16",
                posterPath, 8.5, 30000, genres, runtime, tagline, "The Dark Knight", "tt0468569");
    }
}
