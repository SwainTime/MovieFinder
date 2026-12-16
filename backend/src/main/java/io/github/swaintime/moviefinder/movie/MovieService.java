package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.tmdb.TmdbClient;
import io.github.swaintime.moviefinder.tmdb.TmdbGenreLookup;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.springframework.stereotype.Service;

@Service
public class MovieService {
    private final TmdbClient tmdbClient;
    private final TmdbGenreLookup genreLookup;
    private final MovieMapper mapper;

    public MovieService(TmdbClient tmdbClient, TmdbGenreLookup genreLookup, MovieMapper mapper) {
        this.tmdbClient = tmdbClient;
        this.genreLookup = genreLookup;
        this.mapper = mapper;
    }

    public MovieSearchResponse search(String query, int page, Integer year) {
        TmdbSearchResponse response = tmdbClient.searchMovies(query.trim(), page, year);
        return mapper.toSearchResponse(response, genreLookup.genreNames());
    }
}
