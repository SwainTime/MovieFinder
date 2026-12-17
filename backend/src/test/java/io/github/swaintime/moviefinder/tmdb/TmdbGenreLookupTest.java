package io.github.swaintime.moviefinder.tmdb;

import io.github.swaintime.moviefinder.tmdb.response.TmdbGenre;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenreListResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TmdbGenreLookupTest {

    private final TmdbClient client = mock(TmdbClient.class);
    private final TmdbGenreLookup lookup = new TmdbGenreLookup(client);


    @Test
    void mapsGenreIdsToNames() {
        when(client.getGenres()).thenReturn(new TmdbGenreListResponse(List.of(
                new TmdbGenre(28, "Action"),
                new TmdbGenre(80, "Crime"))));

        assertThat(lookup.genreNames())
                .containsEntry(28, "Action")
                .containsEntry(80, "Crime");
    }

    // checks that a fialure doesn't break anything and that failure isn't remembered(cached)
    @Test
    void firstFailSecondWorks() {
        when(client.getGenres())
                .thenThrow(new TmdbException(TmdbException.Reason.UNAVAILABLE, "TMDB down", null))
                .thenReturn(genres());

        assertThat(lookup.genreNames()).isEmpty();
        assertThat(lookup.genreNames()).containsEntry(28, "Action");
    }

    private static TmdbGenreListResponse genres() {
        return new TmdbGenreListResponse(List.of(new TmdbGenre(28, "Action")));
    }
}