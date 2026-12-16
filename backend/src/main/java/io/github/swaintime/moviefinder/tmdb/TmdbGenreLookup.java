package io.github.swaintime.moviefinder.tmdb;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import io.github.swaintime.moviefinder.tmdb.response.TmdbGenre;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenreListResponse;

@Component
public class TmdbGenreLookup {

    private static final Logger log = LoggerFactory.getLogger(TmdbGenreLookup.class);

    private final TmdbClient client;

    public TmdbGenreLookup(TmdbClient client) {
        this.client = client;
    }

    public Map<Integer, String> genreNames() {
        try {
            TmdbGenreListResponse response = client.getGenres();
            List<TmdbGenre> genres = response == null || response.genres() == null
                    ? List.of()
                    : response.genres();
            return genres.stream()
                    .collect(Collectors.toUnmodifiableMap(TmdbGenre::id, TmdbGenre::name, (first, second) -> first));
        } catch (TmdbException e) {
            log.warn("Could not load TMDB genres, continuing without genre names", e);
            return Map.of();
        }
    }
}