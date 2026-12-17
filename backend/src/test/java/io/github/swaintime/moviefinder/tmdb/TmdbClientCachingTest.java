package io.github.swaintime.moviefinder.tmdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import io.github.swaintime.moviefinder.common.CacheConfig;

@SpringJUnitConfig
class TmdbClientCachingTest {

    private static final String SEARCH_URL = "https://api.test/3/search/movie?query=batman&page=1&include_adult=false";
    private static final String EMPTY_SEARCH = """
            { "page": 1, "results": [], "total_pages": 1, "total_results": 0 }
            """;

    @Configuration
    @Import({CacheConfig.class, TmdbClient.class})
    static class TestConfig {

        @Bean
        RestClient.Builder restClientBuilder() {
            return RestClient.builder().baseUrl("https://api.test/3");
        }

        @Bean
        MockRestServiceServer mockServer(RestClient.Builder builder) {
            return MockRestServiceServer.bindTo(builder).build();
        }

        @Bean
        RestClient tmdbRestClient(RestClient.Builder builder, MockRestServiceServer server) {
            return builder.build();
        }
    }

    @Autowired
    private TmdbClient client;

    @Autowired
    private MockRestServiceServer server;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

    @AfterEach
    void resetServer() {
        server.reset();
    }

    @Test
    void sameSearchIsFetchedFromTmdbOnlyOnce() {
        server.expect(once(), requestTo(SEARCH_URL))
                .andRespond(withSuccess(EMPTY_SEARCH, MediaType.APPLICATION_JSON));

        client.searchMovies("batman", 1, null);
        client.searchMovies("batman", 1, null);

        server.verify();
    }

    @Test
    void differentPagesAreCachedSeparately() {
        server.expect(once(), requestTo(SEARCH_URL))
                .andRespond(withSuccess(EMPTY_SEARCH, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("https://api.test/3/search/movie?query=batman&page=2&include_adult=false"))
                .andRespond(withSuccess(EMPTY_SEARCH, MediaType.APPLICATION_JSON));

        client.searchMovies("batman", 1, null);
        client.searchMovies("batman", 2, null);
        client.searchMovies("batman", 1, null);

        server.verify();
    }

    @Test
    void failuresAreNotCached() {
        server.expect(once(), requestTo(SEARCH_URL))
                .andRespond(withServerError());
        server.expect(once(), requestTo(SEARCH_URL))
                .andRespond(withSuccess(EMPTY_SEARCH, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.searchMovies("batman", 1, null))
                .isInstanceOf(TmdbException.class);
        assertThat(client.searchMovies("batman", 1, null)).isNotNull();

        server.verify();
    }

    @Test
    void notFoundIsNotCached() {
        server.expect(times(2), requestTo("https://api.test/3/movie/999"))
                .andRespond(withResourceNotFound());

        assertThat(client.getMovieDetails(999)).isEmpty();
        assertThat(client.getMovieDetails(999)).isEmpty();

        server.verify();
    }

    @Test
    void genresAreFetchedOnlyOnce() {
        server.expect(once(), requestTo("https://api.test/3/genre/movie/list"))
                .andRespond(withSuccess("""
                        { "genres": [ { "id": 28, "name": "Action" } ] }
                        """, MediaType.APPLICATION_JSON));

        client.getGenres();
        client.getGenres();

        server.verify();
    }
}