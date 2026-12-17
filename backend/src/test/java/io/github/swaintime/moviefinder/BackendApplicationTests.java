package io.github.swaintime.moviefinder;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "tmdb.api-token=test-token")
class BackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
