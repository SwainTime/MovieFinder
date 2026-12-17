package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.tmdb.TmdbClient;
import io.github.swaintime.moviefinder.tmdb.TmdbGenreLookup;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.springframework.stereotype.Service;

import java.util.Locale;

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

    public MovieSearchResponse search(SearchCriteria criteria) {
        String query = criteria.query().trim().toLowerCase(Locale.ROOT);
        TmdbSearchResponse response = tmdbClient.searchMovies(query, criteria.page(), criteria.year());
        return mapper.toSearchResponse(response, genreLookup.genreNames());
    }

    public MovieDetails details(long id) {
        TmdbMovieDetails movie = tmdbClient.getMovieDetails(id)
                .orElseThrow(() -> new MovieNotFoundException(id));
        return mapper.toDetails(movie);
    }
}
