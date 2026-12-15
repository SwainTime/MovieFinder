package io.github.swaintime.moviefinder.tmdb.response;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

import java.util.List;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record TmdbMovieDetails(
        Integer id,
        String title,
        String overview,
        String releaseDate,
        String posterPath,
        Double voteAverage,
        Integer voteCount,
        List<TmdbGenre> genres,
        Integer runtime,
        String tagline,
        String originalTitle,
        String imdbId
) {}
