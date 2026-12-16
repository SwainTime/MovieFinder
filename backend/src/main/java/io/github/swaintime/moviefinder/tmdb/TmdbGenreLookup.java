package io.github.swaintime.moviefinder.tmdb;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import io.github.swaintime.moviefinder.tmdb.response.TmdbGenre;
import io.github.swaintime.moviefinder.tmdb.response.TmdbGenreListResponse;

@Component
public class TmdbGenreLookup {

    private static final Logger log = LoggerFactory.getLogger(TmdbGenreLookup.class);

    private final TmdbClient client;
    private volatile Map<Integer, String> genreNames;

    public TmdbGenreLookup(TmdbClient client) {
        this.client = client;
    }

    public Map<Integer, String> genreNames() {
        Map<Integer, String> names = genreNames;
        if (names == null) {
            names = loadGenreNames();
        }
        return names;
    }

    private synchronized Map<Integer, String> loadGenreNames() {
        if (genreNames != null) {
            return genreNames;
        }
        try {
            TmdbGenreListResponse response = client.getGenres();
            List<TmdbGenre> genres = response == null || response.genres() == null
                    ? List.of()
                    : response.genres();
            genreNames = genres.stream()
                    .collect(Collectors.toUnmodifiableMap(TmdbGenre::id, TmdbGenre::name));
            return genreNames;
        } catch (RestClientException e) {
            log.warn("Could not load TMDB genres, continuing without genre names", e);
            return Map.of();
        }
    }
}