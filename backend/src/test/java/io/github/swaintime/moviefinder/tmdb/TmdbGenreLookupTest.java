package io.github.swaintime.moviefinder.tmdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

import io.github.swaintime.moviefinder.tmdb.response.TmdbGenre;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenreListResponse;

class TmdbGenreLookupTest {

    private final TmdbClient client = mock(TmdbClient.class);
    private final TmdbGenreLookup lookup = new TmdbGenreLookup(client);


    @Test
    void loadsGenresOnlyOnce() {
        when(client.getGenres()).thenReturn(genres());

        assertThat(lookup.genreNames()).containsEntry(28, "Action");
        lookup.genreNames();

        verify(client, times(1)).getGenres();
    }

    // checks that a fialure doesn't break anything and that failure isn't remembered(cached)
    @Test
    void firstFailSecondWorks() {
        when(client.getGenres())
                .thenThrow(new RestClientException("TMDB down"))
                .thenReturn(genres());

        assertThat(lookup.genreNames()).isEmpty();
        assertThat(lookup.genreNames()).containsEntry(28, "Action");
    }

    private static TmdbGenreListResponse genres() {
        return new TmdbGenreListResponse(List.of(new TmdbGenre(28, "Action")));
    }
}