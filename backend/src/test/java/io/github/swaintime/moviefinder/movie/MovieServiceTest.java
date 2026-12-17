package io.github.swaintime.moviefinder.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.movie.dto.MovieSummary;
import io.github.swaintime.moviefinder.tmdb.TmdbException;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
import org.junit.jupiter.api.Test;

import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.tmdb.TmdbClient;
import io.github.swaintime.moviefinder.tmdb.TmdbGenreLookup;
import io.github.swaintime.moviefinder.tmdb.TmdbProperties;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieResult;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;

class MovieServiceTest {

    private final TmdbClient tmdbClient = mock(TmdbClient.class);
    private final TmdbGenreLookup genreLookup = mock(TmdbGenreLookup.class);
    private final MovieMapper mapper = new MovieMapper(new TmdbProperties(
            "https://api.test/3",
            "https://image.test/t/p",
            "w500",
            "test-token",
            Duration.ofSeconds(2),
            Duration.ofSeconds(5)));

    private final MovieService service = new MovieService(tmdbClient, genreLookup, mapper,  new MovieFilter());

    @Test
    void searchTrimAndGenres() {
        TmdbMovieResult movie = new TmdbMovieResult(155, "The Dark Knight", "Story.", "2008-07-16",
                "/poster.jpg", 8.5, 30000, List.of(28));
        when(tmdbClient.searchMovies("batman", 1, 2008))
                .thenReturn(new TmdbSearchResponse(1, List.of(movie), 1, 1));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(new SearchCriteria("  Batman  ", 1, 2008, null, null, null));

        verify(tmdbClient).searchMovies("batman", 1, 2008);
        assertThat(result.results()).hasSize(1);
        assertThat(result.results().get(0).title()).isEqualTo("The Dark Knight");
        assertThat(result.results().get(0).genres()).containsExactly("Action");
    }

    @Test
    void detailsMapsMovieWhenFound() {
        TmdbMovieDetails movie = new TmdbMovieDetails(155, "The Dark Knight", "Story.", "2008-07-16",
                "/poster.jpg", 8.5, 30000, List.of(), 152, null, "The Dark Knight", "tt0468569");
        when(tmdbClient.getMovieDetails(155)).thenReturn(Optional.of(movie));

        MovieDetails result = service.details(155);

        assertThat(result.title()).isEqualTo("The Dark Knight");
        assertThat(result.runtime()).isEqualTo(152);
    }

    @Test
    void detailsThrowsWhenMovieDoesNotExist() {
        when(tmdbClient.getMovieDetails(999)).thenReturn(Optional.empty());

        assertThrows(MovieNotFoundException.class, () -> service.details(999));
    }

    @Test
    void filteredSearchPoolsAtMostFiveTmdbPages() {
        for (int page = 1; page <= 5; page++) {
            when(tmdbClient.searchMovies("batman", page, null)).thenReturn(tmdbPage(page, 10, page));
        }
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(criteria("Action", 1));

        verify(tmdbClient, never()).searchMovies("batman", 6, null);
        assertThat(result.totalResults()).isEqualTo(5);
        assertThat(result.resultsLimited()).isTrue();
    }

    @Test
    void filteredSearchOnlyFetchesExistingPages() {
        when(tmdbClient.searchMovies("batman", 1, null)).thenReturn(tmdbPage(1, 2, 1));
        when(tmdbClient.searchMovies("batman", 2, null)).thenReturn(tmdbPage(2, 2, 2));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(criteria("Action", 1));

        verify(tmdbClient, never()).searchMovies("batman", 3, null);
        assertThat(result.totalResults()).isEqualTo(2);
        assertThat(result.resultsLimited()).isFalse();
    }

    @Test
    void filteredResultsArePaginatedByTheBackend() {
        List<TmdbMovieResult> firstTwenty = new ArrayList<>();
        List<TmdbMovieResult> nextFive = new ArrayList<>();
        for (int id = 1; id <= 20; id++) {
            firstTwenty.add(tmdbMovie(id));
        }
        for (int id = 21; id <= 25; id++) {
            nextFive.add(tmdbMovie(id));
        }
        when(tmdbClient.searchMovies("batman", 1, null)).thenReturn(new TmdbSearchResponse(1, firstTwenty, 2, 25));
        when(tmdbClient.searchMovies("batman", 2, null)).thenReturn(new TmdbSearchResponse(2, nextFive, 2, 25));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(criteria("Action", 2));

        assertThat(result.page()).isEqualTo(2);
        assertThat(result.totalPages()).isEqualTo(2);
        assertThat(result.totalResults()).isEqualTo(25);
        assertThat(result.results()).extracting(MovieSummary::id).containsExactly(21L, 22L, 23L, 24L, 25L);
    }

    @Test
    void pageBeyondTheLastIsEmpty() {
        when(tmdbClient.searchMovies("batman", 1, null)).thenReturn(tmdbPage(1, 1, 1));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(criteria("Action", 3));

        assertThat(result.results()).isEmpty();
        assertThat(result.totalResults()).isEqualTo(1);
    }

    @Test
    void duplicateMoviesAcrossPagesAreRemoved() {
        when(tmdbClient.searchMovies("batman", 1, null))
                .thenReturn(new TmdbSearchResponse(1, List.of(tmdbMovie(1), tmdbMovie(2)), 2, 4));
        when(tmdbClient.searchMovies("batman", 2, null))
                .thenReturn(new TmdbSearchResponse(2, List.of(tmdbMovie(2), tmdbMovie(3)), 2, 4));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(criteria("Action", 1));

        assertThat(result.results()).extracting(MovieSummary::id).containsExactly(1L, 2L, 3L);
    }

    @Test
    void pagesStayInOrderWhenAnEarlierPageIsSlower() {
        when(tmdbClient.searchMovies("batman", 1, null)).thenReturn(tmdbPage(1, 3, 1));
        when(tmdbClient.searchMovies("batman", 2, null)).thenAnswer(invocation -> {
            Thread.sleep(200);
            return tmdbPage(2, 3, 2);
        });
        when(tmdbClient.searchMovies("batman", 3, null)).thenReturn(tmdbPage(3, 3, 3));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        MovieSearchResponse result = service.search(criteria("Action", 1));

        assertThat(result.results()).extracting(MovieSummary::id).containsExactly(1L, 2L, 3L);
    }

    @Test
    void failureOnAnyPageKeepsItsTmdbReason() {
        when(tmdbClient.searchMovies("batman", 1, null)).thenReturn(tmdbPage(1, 3, 1));
        when(tmdbClient.searchMovies("batman", 2, null)).thenReturn(tmdbPage(2, 3, 2));
        when(tmdbClient.searchMovies("batman", 3, null))
                .thenThrow(new TmdbException(TmdbException.Reason.TIMEOUT, "timed out", null));
        when(genreLookup.genreNames()).thenReturn(Map.of(28, "Action"));

        assertThatThrownBy(() -> service.search(criteria("Action", 1)))
                .isInstanceOfSatisfying(TmdbException.class,
                        e -> assertThat(e.reason()).isEqualTo(TmdbException.Reason.TIMEOUT));
    }

    private static SearchCriteria criteria(String genre, int page) {
        return new SearchCriteria("batman", page, null, genre, null, null);
    }

    private static TmdbSearchResponse tmdbPage(int page, int totalPages, int movieId) {
        return new TmdbSearchResponse(page, List.of(tmdbMovie(movieId)), totalPages, totalPages);
    }

    private static TmdbMovieResult tmdbMovie(int id) {
        return new TmdbMovieResult(id, "Movie " + id, "Story.", "2008-07-16", "/poster.jpg", 7.0, 100, List.of(28));
    }
}