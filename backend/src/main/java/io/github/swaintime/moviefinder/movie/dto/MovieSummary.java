package io.github.swaintime.moviefinder.movie.dto;

import java.time.LocalDate;
import java.util.List;

public record MovieSummary(
        long id,
        String title,
        LocalDate releaseDate,
        String overview,
        String posterUrl,
        Double rating,
        int voteCount,
        List<String> genres) {

    public MovieSummary {
        genres = List.copyOf(genres);
    }
}