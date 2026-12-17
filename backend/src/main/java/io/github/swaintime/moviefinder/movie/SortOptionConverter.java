package io.github.swaintime.moviefinder.movie;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class SortOptionConverter implements Converter<String, SortOption> {

    @Override
    public SortOption convert(String source) {
        return SortOption.fromValue(source.trim());
    }
}