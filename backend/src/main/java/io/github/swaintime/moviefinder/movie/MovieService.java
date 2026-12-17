package io.github.swaintime.moviefinder.movie;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.movie.dto.MovieSummary;
import io.github.swaintime.moviefinder.tmdb.TmdbClient;
import io.github.swaintime.moviefinder.tmdb.TmdbGenreLookup;
import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class MovieService {
    static final int MAX_PAGES = 5;
    static final int PAGE_SIZE = 20;

    private final TmdbClient tmdbClient;
    private final TmdbGenreLookup genreLookup;
    private final MovieMapper mapper;
    private final MovieFilter filter;

    public MovieService(TmdbClient tmdbClient, TmdbGenreLookup genreLookup, MovieMapper mapper, MovieFilter filter) {
        this.tmdbClient = tmdbClient;
        this.genreLookup = genreLookup;
        this.mapper = mapper;
        this.filter = filter;
    }

    public MovieSearchResponse search(SearchCriteria criteria) {
        String query = criteria.query().trim().toLowerCase(Locale.ROOT);

        if (!criteria.hasFiltersOrSorting()) {
            TmdbSearchResponse response = tmdbClient.searchMovies(query, criteria.page(), criteria.year());
            return mapper.toSearchResponse(response, genreLookup.genreNames());
        }
        return searchPooled(query, criteria);
    }

    public MovieDetails details(long id) {
        TmdbMovieDetails movie = tmdbClient.getMovieDetails(id)
                .orElseThrow(() -> new MovieNotFoundException(id));
        return mapper.toDetails(movie);
    }

    private MovieSearchResponse searchPooled(String query, SearchCriteria criteria) {
        TmdbSearchResponse firstPage = tmdbClient.searchMovies(query, 1, criteria.year());
        int pagesToFetch = Math.min(firstPage.totalPages(), MAX_PAGES);

        List<TmdbSearchResponse> pages = new ArrayList<>();
        pages.add(firstPage);
        pages.addAll(fetchRemainingPages(query, criteria.year(), pagesToFetch));

        Map<Integer, String> genreNames = genreLookup.genreNames();
        List<MovieSummary> pooled = pages.stream()
                .flatMap(page -> page.results() == null ? Stream.empty() : page.results().stream())
                .map(movie -> mapper.toSummary(movie, genreNames))
                .collect(Collectors.toMap(MovieSummary::id, movie -> movie, (first, duplicate) -> first, LinkedHashMap::new))
                .values()
                .stream()
                .toList();

        List<MovieSummary> matches = filter.apply(pooled, criteria);
        boolean resultsLimited = firstPage.totalPages() > MAX_PAGES;
        return paginate(matches, criteria.page(), resultsLimited);
    }

    private static MovieSearchResponse paginate(List<MovieSummary> movies, int page, boolean resultsLimited) {
        int totalResults = movies.size();
        int totalPages = (totalResults + PAGE_SIZE - 1) / PAGE_SIZE;
        int from = Math.min((page - 1) * PAGE_SIZE, totalResults);
        int to = Math.min(from + PAGE_SIZE, totalResults);
        return new MovieSearchResponse(movies.subList(from, to), page, totalPages, totalResults, resultsLimited);
    }

    private List<TmdbSearchResponse> fetchRemainingPages(String query, Integer year, int lastPage) {
        if (lastPage < 2) {
            return List.of();
        }
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<TmdbSearchResponse>> futures = new ArrayList<>();
            for (int page = 2; page <= lastPage; page++) {
                int pageNumber = page;
                futures.add(executor.submit(() -> tmdbClient.searchMovies(query, pageNumber, year)));
            }

            List<TmdbSearchResponse> pages = new ArrayList<>();
            for (Future<TmdbSearchResponse> future : futures) {
                pages.add(await(future));
            }
            return pages;
        }
    }

    private static <T> T await(Future<T> future) {
        try {
            return future.get();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("Fetching a TMDB page failed", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while fetching TMDB pages", e);
        }
    }
}
