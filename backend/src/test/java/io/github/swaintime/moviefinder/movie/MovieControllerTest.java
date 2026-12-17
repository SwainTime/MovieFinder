package io.github.swaintime.moviefinder.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import io.github.swaintime.moviefinder.movie.dto.MovieDetails;
import io.github.swaintime.moviefinder.tmdb.TmdbException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;

import io.github.swaintime.moviefinder.movie.dto.MovieSearchResponse;
import io.github.swaintime.moviefinder.movie.dto.MovieSummary;

@WebMvcTest(controllers = MovieController.class, properties = "tmdb.api-token=test-token")
class MovieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovieService movieService;

    @Test
    void returnsSearchResultsAsJson() throws Exception {
        MovieSummary movie = new MovieSummary(155, "The Dark Knight", LocalDate.of(2008, 7, 16),
                "Story.", "https://image.test/t/p/w500/poster.jpg", 8.5, 30000, List.of("Action"));
        when(movieService.search(new SearchCriteria("batman", 1, null, null, null, null)))
                .thenReturn(new MovieSearchResponse(List.of(movie), 1, 1, 1, false));

        mockMvc.perform(get("/api/movies").param("query", "batman"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].title").value("The Dark Knight"))
                .andExpect(jsonPath("$.results[0].releaseDate").value("2008-07-16"))
                .andExpect(jsonPath("$.results[0].genres[0]").value("Action"))
                .andExpect(jsonPath("$.totalResults").value(1));
    }

    @Test
    void passesPageAndYearToService() throws Exception {
        when(movieService.search(new SearchCriteria("batman", 1, null, null, null, null)))
                .thenReturn(new MovieSearchResponse(List.of(), 3, 0, 0, false));

        mockMvc.perform(get("/api/movies")
                        .param("query", "batman")
                        .param("page", "3")
                        .param("year", "2008"))
                .andExpect(status().isOk());

        verify(movieService).search(new SearchCriteria("batman", 3, 2008, null, null, null));
    }

    @Test
    void rejectsMissingQuery() throws Exception {
        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movieService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejectsBlankQuery(String query) throws Exception {
        mockMvc.perform(get("/api/movies").param("query", query))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movieService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "501", "abc"})
    void rejectsInvalidPage(String page) throws Exception {
        mockMvc.perform(get("/api/movies").param("query", "batman").param("page", page))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movieService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"999", "3000", "abc"})
    void rejectsInvalidYear(String year) throws Exception {
        mockMvc.perform(get("/api/movies").param("query", "batman").param("year", year))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movieService);
    }

    @Test
    void returnsMovieDetails() throws Exception {
        MovieDetails movie = new MovieDetails(155, "The Dark Knight", "The Dark Knight",
                LocalDate.of(2008, 7, 16), "Story.", null, 8.5, 30000, List.of("Action"),
                152, null, "tt0468569");
        when(movieService.details(155)).thenReturn(movie);

        mockMvc.perform(get("/api/movies/155"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("The Dark Knight"))
                .andExpect(jsonPath("$.runtime").value(152));
    }

    @Test
    void returns404WhenMovieDoesNotExist() throws Exception {
        when(movieService.details(999)).thenThrow(new MovieNotFoundException(999));

        mockMvc.perform(get("/api/movies/999"))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "abc"})
    void rejectsInvalidMovieId(String id) throws Exception {
        mockMvc.perform(get("/api/movies/" + id))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movieService);
    }

    @Test
    void validationErrorsUseTheErrorFormat() throws Exception {
        mockMvc.perform(get("/api/movies").param("query", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(containsString("query")))
                .andExpect(jsonPath("$.path").value("/api/movies"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void missingQueryNamesTheParameter() throws Exception {
        mockMvc.perform(get("/api/movies"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required parameter 'query'"));
    }

    @Test
    void unknownMovieUsesTheErrorFormat() throws Exception {
        when(movieService.details(999)).thenThrow(new MovieNotFoundException(999));

        mockMvc.perform(get("/api/movies/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Movie with id 999 not found"));
    }

    @ParameterizedTest
    @CsvSource({
            "TIMEOUT, 504",
            "RATE_LIMITED, 503",
            "UNAVAILABLE, 502",
            "AUTHENTICATION_FAILED, 500"
    })
    void tmdbFailuresMapToStatusCodes(TmdbException.Reason reason, int expectedStatus) throws Exception {
        when(movieService.search(new SearchCriteria("batman", 1, null, null, null, null)))
                .thenThrow(new TmdbException(reason, "internal detail", null));

        String body = mockMvc.perform(get("/api/movies").param("query", "batman"))
                .andExpect(status().is(expectedStatus))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body).doesNotContain("internal detail");
    }

    @Test
    void unexpectedErrorsDoNotLeakDetails() throws Exception {
        when(movieService.search(new SearchCriteria("batman", 1, null, null, null, null)))
                .thenThrow(new IllegalStateException("secret internal detail"));

        mockMvc.perform(get("/api/movies").param("query", "batman"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."));
    }

    @Test
    void unknownPathReturns404() throws Exception {
        mockMvc.perform(get("/api/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void wrongMethodReturns405() throws Exception {
        mockMvc.perform(post("/api/movies"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void passesFiltersAndSortingToService() throws Exception {
        SearchCriteria expected = new SearchCriteria("batman", 1, null, "Action", 7.5, SortOption.RELEASE_DATE);
        when(movieService.search(expected)).thenReturn(new MovieSearchResponse(List.of(), 1, 0, 0, false));

        mockMvc.perform(get("/api/movies")
                        .param("query", "batman")
                        .param("genre", " Action ")
                        .param("minRating", "7.5")
                        .param("sort", "releaseDate"))
                .andExpect(status().isOk());

        verify(movieService).search(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "10.5", "abc"})
    void rejectsInvalidMinRating(String minRating) throws Exception {
        mockMvc.perform(get("/api/movies").param("query", "batman").param("minRating", minRating))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(movieService);
    }

    @Test
    void rejectsUnknownSortOption() throws Exception {
        mockMvc.perform(get("/api/movies").param("query", "batman").param("sort", "banana"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'sort'"));

        verifyNoInteractions(movieService);
    }
}