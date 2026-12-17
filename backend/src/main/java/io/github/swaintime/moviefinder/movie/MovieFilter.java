package io.github.swaintime.moviefinder.movie;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import io.github.swaintime.moviefinder.movie.dto.MovieSummary;

@Component
public class MovieFilter {

    public List<MovieSummary> apply(List<MovieSummary> movies, SearchCriteria criteria) {
        Stream<MovieSummary> stream = movies.stream();

        if (criteria.genre() != null) {
            stream = stream.filter(movie -> movie.genres().stream()
                    .anyMatch(name -> name.equalsIgnoreCase(criteria.genre())));
        }
        if (criteria.minRating() != null) {
            stream = stream.filter(movie -> movie.rating() != null && movie.rating() >= criteria.minRating());
        }
        if (criteria.sort() != null) {
            if (criteria.sort() == SortOption.RATING) {
                stream = stream.sorted(Comparator
                        .comparing(MovieSummary::rating, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(MovieSummary::voteCount, Comparator.reverseOrder()));
            } else if (criteria.sort() == SortOption.RELEASE_DATE) {
                stream = stream.sorted(Comparator
                        .comparing(MovieSummary::releaseDate, Comparator.nullsLast(Comparator.reverseOrder())));
            }
        }

        return stream.toList();
    }
}