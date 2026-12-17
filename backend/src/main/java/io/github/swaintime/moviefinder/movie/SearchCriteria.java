package io.github.swaintime.moviefinder.movie;

public record SearchCriteria(
        String query,
        int page,
        Integer year,
        String genre,
        Double minRating,
        SortOption sort) {

    public boolean hasFiltersOrSorting() {
        return genre != null || minRating != null || sort != null;
    }
}