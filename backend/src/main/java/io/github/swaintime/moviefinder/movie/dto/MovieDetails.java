package io.github.swaintime.moviefinder.movie.dto;

import java.time.LocalDate;
import java.util.List;

public record MovieDetails(
        long id,
        String title,
        String originalTitle,
        LocalDate releaseDate,
        String overview,
        String posterUrl,
        Double rating,
        int voteCount,
        List<String> genres,
        Integer runtime,
        String tagline,
        String imdbId) {

    public MovieDetails {
        genres = List.copyOf(genres);
    }
}