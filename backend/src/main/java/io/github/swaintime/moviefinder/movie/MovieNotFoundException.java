package io.github.swaintime.moviefinder.movie;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(long id) {
        super("Movie with id " + id + " not found");
    }
}