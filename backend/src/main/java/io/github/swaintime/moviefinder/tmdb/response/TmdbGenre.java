package io.github.swaintime.moviefinder.tmdb.response;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record TmdbGenre(
        Integer id,
        String name
) {}
