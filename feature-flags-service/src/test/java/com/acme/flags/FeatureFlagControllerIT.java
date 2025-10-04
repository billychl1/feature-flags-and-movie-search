package com.acme.flags;


import com.acme.flags.domain.FeatureFlag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;


import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class FeatureFlagControllerIT {


    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("flags").withUsername("flags").withPassword("flags");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379)
            .waitingFor(org.testcontainers.containers.wait.strategy.Wait.forListeningPort());


    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
        r.add("spring.data.redis.host", redis::getHost);
        r.add("spring.data.redis.port", () -> redis.getFirstMappedPort());
    }

    @Autowired
    TestRestTemplate http;

    @Autowired
    StringRedisTemplate redisTemplate;

    @Test
    void crudFlag() {
        // Create
        FeatureFlag f = new FeatureFlag("dark_mode", true, "Dark theme", null);
        ResponseEntity<FeatureFlag> created = http.postForEntity("/flags", f, FeatureFlag.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Read
        ResponseEntity<FeatureFlag> got = http.getForEntity("/flags/dark_mode", FeatureFlag.class);
        assertThat(got.getBody().isEnabled()).isTrue();

        // Update
        f.setDescription("Updated Dark theme");
        f.setEnabled(false);
        http.put("/flags/dark_mode", f);
        ResponseEntity<FeatureFlag> updated = http.getForEntity("/flags/dark_mode", FeatureFlag.class);
        assertThat(updated.getBody().getDescription()).isEqualTo("Updated Dark theme");
        assertThat(updated.getBody().isEnabled()).isFalse();

        // Delete
        http.delete("/flags/dark_mode");
        ResponseEntity<FeatureFlag> deleted = http.getForEntity("/flags/dark_mode", FeatureFlag.class);
        assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void enableFlag() {
        // Create a feature flag
        FeatureFlag f = new FeatureFlag("dark_mode", false, "Dark theme", null);
        http.postForEntity("/flags", f, FeatureFlag.class);
        http.put("/flags/dark_mode/enable", null);
        ResponseEntity<FeatureFlag> updated = http.getForEntity("/flags/dark_mode", FeatureFlag.class);
        assertThat(updated.getBody().isEnabled()).isTrue();
    }

    @Test
    void disableFlag() {
        // Create a feature flag
        FeatureFlag f = new FeatureFlag("dark_mode", true, "Dark theme", null);
        http.postForEntity("/flags", f, FeatureFlag.class);
        http.put("/flags/dark_mode/disable", null);
        ResponseEntity<FeatureFlag> updated = http.getForEntity("/flags/dark_mode", FeatureFlag.class);
        assertThat(updated.getBody().isEnabled()).isFalse();
    }
}
