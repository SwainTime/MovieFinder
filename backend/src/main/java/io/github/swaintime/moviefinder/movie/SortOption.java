package io.github.swaintime.moviefinder.movie;

import java.util.Locale;

public enum SortOption {
    RATING,
    RELEASE_DATE;

    public static SortOption fromValue(String value) {
        value = value.toLowerCase(Locale.ROOT);
        if (value.equals("rating")) {
            return RATING;
        }
        if (value.equals("releasedate")) {
            return RELEASE_DATE;
        }
        throw new IllegalArgumentException("Unknown sort option: " + value);
    }
}
