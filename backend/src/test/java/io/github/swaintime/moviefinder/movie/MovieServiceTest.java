package io.github.swaintime.moviefinder.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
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

    private final MovieService service = new MovieService(tmdbClient, genreLookup, mapper);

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
}