package io.github.swaintime.moviefinder.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import tools.jackson.databind.json.JsonMapper;

class RateLimitFilterTest {

    private static final long SECOND = 1000000000L;

    private final AtomicLong now = new AtomicLong(0);
    private final RateLimitFilter filter = new RateLimitFilter(
            new RateLimitProperties(2, Duration.ofSeconds(2)),
            JsonMapper.builder().build(),
            now::get);

    @Test
    void allowsRequestsWithinTheLimit() throws Exception {
        assertThat(send("GET", "1.1.1.1").getStatus()).isEqualTo(200);
        assertThat(send("GET", "1.1.1.1").getStatus()).isEqualTo(200);
    }

    @Test
    void rejectsRequestsOverTheLimitWith429() throws Exception {
        send("GET", "1.1.1.1");
        send("GET", "1.1.1.1");

        MockHttpServletResponse response = send("GET", "1.1.1.1");

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("1");
        assertThat(response.getContentType()).isEqualTo("application/json");
        assertThat(response.getContentAsString()).contains(":429", "Too many requests");
    }

    @Test
    void eachIpHasItsOwnLimit() throws Exception {
        send("GET", "1.1.1.1");
        send("GET", "1.1.1.1");

        assertThat(send("GET", "2.2.2.2").getStatus()).isEqualTo(200);
    }

    @Test
    void allowsRequestsAgainAfterRefill() throws Exception {
        send("GET", "1.1.1.1");
        send("GET", "1.1.1.1");
        assertThat(send("GET", "1.1.1.1").getStatus()).isEqualTo(429);

        now.addAndGet(SECOND);

        assertThat(send("GET", "1.1.1.1").getStatus()).isEqualTo(200);
    }

    @Test
    void corsPreflightsAreNotCounted() throws Exception {
        for (int i = 0; i < 5; i++) {
            send("OPTIONS", "1.1.1.1");
        }

        assertThat(send("GET", "1.1.1.1").getStatus()).isEqualTo(200);
    }

    @Test
    void rejectedRequestsDoNotReachTheController() throws Exception {
        send("GET", "1.1.1.1");
        send("GET", "1.1.1.1");

        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request("GET", "1.1.1.1"), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNull();
    }

    private MockHttpServletResponse send(String method, String ip) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request(method, ip), response, new MockFilterChain());
        return response;
    }

    private static MockHttpServletRequest request(String method, String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api/movies");
        request.setRemoteAddr(ip);
        return request;
    }
}