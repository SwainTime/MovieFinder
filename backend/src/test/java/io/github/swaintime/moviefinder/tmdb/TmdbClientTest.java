package io.github.swaintime.moviefinder.tmdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.Optional;

import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.client.RestClient;

import io.github.swaintime.moviefinder.tmdb.response.TmdbMovieResult;
import io.github.swaintime.moviefinder.tmdb.response.TmdbSearchResponse;

class TmdbClientTest {

    private static final String emptySearch = """
            { "page": 1, "results": [], "total_pages": 1, "total_results": 0 }
            """;

    private MockRestServiceServer server;
    private TmdbClient client;

    @BeforeEach
    void setUp() {
        TmdbProperties properties = new TmdbProperties(
                "https://api.test/3",
                "https://image.test/t/p",
                "w500",
                "test-token",
                Duration.ofSeconds(2),
                Duration.ofSeconds(5));

        RestClient configured = new TmdbClientConfig().tmdbRestClient(RestClient.builder(), properties);
        RestClient.Builder builder = configured.mutate();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TmdbClient(builder.build());
    }

    // ensures fast & furious arrives properly since & could interfere with the URI
    @Test
    void searchEncodesQueryAndSendsBearerToken() {
        server.expect(requestTo(
                        "https://api.test/3/search/movie?query=fast%20%26%20furious&page=1&include_adult=false"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andRespond(withSuccess(emptySearch, MediaType.APPLICATION_JSON));

        client.searchMovies("fast & furious", 1, null);

        server.verify();
    }

    // tests if the optional year works properly, since the year is optional,
    // so primary_release_year must only be added to the URI when a year is given.
    @Test
    void searchAddsReleaseYearOnlyWhenGiven() {
        server.expect(requestTo(
                        "https://api.test/3/search/movie?query=batman&page=2&include_adult=false&primary_release_year=2008"))
                .andRespond(withSuccess(emptySearch, MediaType.APPLICATION_JSON));

        client.searchMovies("batman", 2, 2008);

        server.verify();
    }

    // tests empty/null fields. TMDB sends "" and null for missing values,
    // the client should pass them through unchanged, and the mapper normalizes them later.
    @Test
    void searchMapsJsonIncludingMissingValues() {
        String json = """
                {
                  "page": 1,
                  "results": [
                    {
                      "id": 155,
                      "title": "The Dark Knight",
                      "overview": "",
                      "release_date": "",
                      "poster_path": null,
                      "vote_average": 8.5,
                      "vote_count": 30000,
                      "genre_ids": [28, 80]
                    }
                  ],
                  "total_pages": 1,
                  "total_results": 1
                }
                """;
        server.expect(requestTo(
                        "https://api.test/3/search/movie?query=batman&page=1&include_adult=false"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        TmdbSearchResponse response = client.searchMovies("batman", 1, null);

        assertThat(response.totalResults()).isEqualTo(1);
        TmdbMovieResult movie = response.results().get(0);
        assertThat(movie.id()).isEqualTo(155);
        assertThat(movie.title()).isEqualTo("The Dark Knight");
        assertThat(movie.releaseDate()).isEmpty();
        assertThat(movie.posterPath()).isNull();
        assertThat(movie.genreIds()).containsExactly(28, 80);
    }

    @Test
    void movieDetailsReturnsMovieWhenFound() {
        server.expect(requestTo("https://api.test/3/movie/155"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andRespond(withSuccess("""
                    { "id": 155, "title": "The Dark Knight", "runtime": 152 }
                    """, MediaType.APPLICATION_JSON));

        Optional<TmdbMovieDetails> result = client.getMovieDetails(155);

        assertThat(result).isPresent();
        assertThat(result.get().title()).isEqualTo("The Dark Knight");
        assertThat(result.get().runtime()).isEqualTo(152);
    }

    @Test
    void movieDetailsIsEmptyWhenTmdbReturns404() {
        server.expect(requestTo("https://api.test/3/movie/999999999"))
                .andRespond(withResourceNotFound());

        assertThat(client.getMovieDetails(999999999)).isEmpty();
    }

    @Test
    void invalidTokenBecomesAuthenticationFailed() {
        expectSearch().andRespond(withUnauthorizedRequest());

        assertTmdbFailure(TmdbException.Reason.AUTHENTICATION_FAILED);
    }

    @Test
    void tmdbRateLimitBecomesRateLimited() {
        expectSearch().andRespond(withTooManyRequests());

        assertTmdbFailure(TmdbException.Reason.RATE_LIMITED);
    }

    @Test
    void tmdbServerErrorBecomesUnavailable() {
        expectSearch().andRespond(withServerError());

        assertTmdbFailure(TmdbException.Reason.UNAVAILABLE);
    }

    @Test
    void timeoutBecomesTimeout() {
        expectSearch().andRespond(withException(new HttpTimeoutException("timed out")));

        assertTmdbFailure(TmdbException.Reason.TIMEOUT);
    }

    @Test
    void connectionFailureBecomesUnavailable() {
        expectSearch().andRespond(withException(new ConnectException("connection refused")));

        assertTmdbFailure(TmdbException.Reason.UNAVAILABLE);
    }

    @Test
    void malformedJsonBecomesUnavailable() {
        expectSearch().andRespond(withSuccess("{ this is not json", MediaType.APPLICATION_JSON));

        assertTmdbFailure(TmdbException.Reason.UNAVAILABLE);
    }

    private ResponseActions expectSearch() {
        return server.expect(requestTo(
                "https://api.test/3/search/movie?query=batman&page=1&include_adult=false"));
    }

    private void assertTmdbFailure(TmdbException.Reason reason) {
        assertThatThrownBy(() -> client.searchMovies("batman", 1, null))
                .isInstanceOfSatisfying(TmdbException.class,
                        e -> assertThat(e.reason()).isEqualTo(reason));
    }
}