package io.github.swaintime.moviefinder.movie;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.swaintime.moviefinder.movie.dto.MovieSummary;

class MovieFilterTest {

    private final MovieFilter filter = new MovieFilter();

    private final MovieSummary darkKnight = movie("The Dark Knight", 8.5, 30000, LocalDate.of(2008, 7, 16), List.of("Action", "Crime"));
    private final MovieSummary batmanBegins = movie("Batman Begins", 7.7, 20000, LocalDate.of(2005, 6, 10), List.of("Action"));
    private final MovieSummary legoBatman = movie("The Lego Batman Movie", 7.2, 6000, LocalDate.of(2017, 2, 8), List.of("Animation", "Comedy"));
    private final MovieSummary unrated = movie("Batman Fan Film", null, 0, null, List.of("Action"));

    private final List<MovieSummary> movies = List.of(darkKnight, batmanBegins, legoBatman, unrated);

    @Test
    void returnsMoviesUnchangedWithoutCriteria() {
        assertThat(filter.apply(movies, criteria(null, null, null))).containsExactlyElementsOf(movies);
    }

    @Test
    void filtersByGenreIgnoringCase() {
        assertThat(filter.apply(movies, criteria("action", null, null)))
                .containsExactly(darkKnight, batmanBegins, unrated);
    }

    @Test
    void filtersByMinimumRatingAndExcludesUnratedMovies() {
        assertThat(filter.apply(movies, criteria(null, 7.5, null)))
                .containsExactly(darkKnight, batmanBegins);
    }

    @Test
    void combinesGenreAndMinimumRating() {
        assertThat(filter.apply(movies, criteria("animation", 7.0, null)))
                .containsExactly(legoBatman);
    }

    @Test
    void sortsByRatingHighestFirstWithUnratedLast() {
        assertThat(filter.apply(movies, criteria(null, null, SortOption.RATING)))
                .containsExactly(darkKnight, batmanBegins, legoBatman, unrated);
    }

    @Test
    void breaksRatingTiesByVoteCount() {
        MovieSummary popular = movie("Popular", 8.0, 20000, null, List.of());
        MovieSummary obscure = movie("Obscure", 8.0, 12, null, List.of());

        assertThat(filter.apply(List.of(obscure, popular), criteria(null, null, SortOption.RATING)))
                .containsExactly(popular, obscure);
    }

    @Test
    void sortsByReleaseDateNewestFirstWithMissingDatesLast() {
        assertThat(filter.apply(movies, criteria(null, null, SortOption.RELEASE_DATE)))
                .containsExactly(legoBatman, darkKnight, batmanBegins, unrated);
    }

    @Test
    void keepsOriginalOrderForTies() {
        MovieSummary first = movie("First", 7.0, 100, null, List.of());
        MovieSummary second = movie("Second", 7.0, 100, null, List.of());

        assertThat(filter.apply(List.of(first, second), criteria(null, null, SortOption.RATING)))
                .containsExactly(first, second);
    }

    private static SearchCriteria criteria(String genre, Double minRating, SortOption sort) {
        return new SearchCriteria("batman", 1, null, genre, minRating, sort);
    }

    private static MovieSummary movie(String title, Double rating, int voteCount, LocalDate releaseDate, List<String> genres) {
        return new MovieSummary(title.hashCode(), title, releaseDate, null, null, rating, voteCount, genres);
    }
}