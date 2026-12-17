package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    private final MovieService movieService;

    public MovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @GetMapping
    public MovieSearchResponse search(
            @RequestParam @NotBlank @Size(max = 100) String query,
            @RequestParam(defaultValue = "1") @Min(1) @Max(500) int page,
            @RequestParam(required = false) @Min(1874) @Max(2100) Integer year,
            @RequestParam(required = false) @Size(max = 50) String genre,
            @RequestParam(required = false) @DecimalMin("0.0") @DecimalMax("10.0") Double minRating,
            @RequestParam(required = false) SortOption sort) {
        String normalizedGenre = genre == null || genre.isBlank() ? null : genre.trim();
        return movieService.search(new SearchCriteria(query, page, year, normalizedGenre, minRating, sort));
    }

    @GetMapping("/{id}")
    public MovieDetails details(@PathVariable @Positive long id) {
        return movieService.details(id);
    }
}
