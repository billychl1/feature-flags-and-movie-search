package com.acme.e2e;

import org.awaitility.Awaitility;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.containers.wait.strategy.Wait;

import java.nio.file.Paths;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cross-service end-to-end test validating feature flag propagation from feature-flags-service
 * to movie-search-service using Redis pub/sub. Runs from a dedicated e2e module.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FeatureFlagsToMoviesE2EIT {

    private static final Network network = Network.newNetwork();

    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("flags")
            .withUsername("flags")
            .withPassword("flags")
            .withNetwork(network)
            .withNetworkAliases("postgres");

    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort())
            .withNetwork(network)
            .withNetworkAliases("redis");

    // Build images from sibling service directories
    static ImageFromDockerfile featureFlagsImage = new ImageFromDockerfile()
            .withFileFromPath(".", Paths.get("../feature-flags-service"));

    static ImageFromDockerfile movieSearchImage = new ImageFromDockerfile()
            .withFileFromPath(".", Paths.get("../movie-search-service"));

    static GenericContainer<?> featureFlagsService = new GenericContainer<>(featureFlagsImage)
            .withExposedPorts(8080)
            .withEnv("SPRING_PROFILES_ACTIVE", "docker")
            .withEnv("SPRING_DATASOURCE_URL", "jdbc:postgresql://postgres:5432/flags")
            .withEnv("SPRING_DATASOURCE_USERNAME", "flags")
            .withEnv("SPRING_DATASOURCE_PASSWORD", "flags")
            .withEnv("REDIS_HOST", "redis")
            .withEnv("REDIS_PORT", "6379")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200).withStartupTimeout(Duration.ofMinutes(3)))
            .withNetwork(network)
            .withNetworkAliases("feature-flags-service");

    static GenericContainer<?> movieSearchService = new GenericContainer<>(movieSearchImage)
            .withExposedPorts(8080)
            .withEnv("SPRING_PROFILES_ACTIVE", "docker")
            .withEnv("REDIS_HOST", "redis")
            .withEnv("REDIS_PORT", "6379")
            .withEnv("OMDB_API_KEY", "demo")
            .withEnv("OMDB_BASE_URL", "https://www.omdbapi.com")
            .withEnv("FLAGS_BOOTSTRAP_URL", "http://feature-flags-service:8080/flags")
            .waitingFor(Wait.forHttp("/actuator/health").forStatusCode(200).withStartupTimeout(Duration.ofMinutes(3)))
            .withNetwork(network)
            .withNetworkAliases("movie-search-service");

    static TestRestTemplate http = new TestRestTemplate();

    @BeforeAll
    static void startEnvironment() {
        // Start infra first
        Startables.deepStart(Stream.of(postgres, redis)).join();
        // Then application services in dependency order
        featureFlagsService.start();
        movieSearchService.start();
    }

    @AfterAll
    static void tearDown() {
        if (movieSearchService != null && movieSearchService.isRunning()) movieSearchService.stop();
        if (featureFlagsService != null && featureFlagsService.isRunning()) featureFlagsService.stop();
        if (redis != null && redis.isRunning()) redis.stop();
        if (postgres != null && postgres.isRunning()) postgres.stop();
        network.close();
    }

    private static String flagsBaseUrl() {
        return "http://" + featureFlagsService.getHost() + ":" + featureFlagsService.getMappedPort(8080);
    }

    private static String moviesBaseUrl() {
        return "http://" + movieSearchService.getHost() + ":" + movieSearchService.getMappedPort(8080);
    }

    @Test
    @Order(1)
    void darkModeFlagPropagates() {
        var flagsUrl = flagsBaseUrl() + "/flags";
        var moviesFlagsUrl = moviesBaseUrl() + "/flags";

        http.postForEntity(flagsUrl, Map.of("key", "dark_mode", "enabled", true, "description", "Dark"), Object.class);

        Awaitility.await().atMost(15, TimeUnit.SECONDS).pollInterval(Duration.ofMillis(400))
                .untilAsserted(() -> {
                    ResponseEntity<Map> resp = http.getForEntity(moviesFlagsUrl, Map.class);
                    assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
                    assertThat(resp.getBody()).containsEntry("dark_mode", true);
                });
    }

    @Test
    @Order(2)
    void maintenanceModeBlocksSearch() {
        var flagsUrl = flagsBaseUrl() + "/flags";
        var searchUrl = moviesBaseUrl() + "/search?title=Test";

        http.postForEntity(flagsUrl, Map.of("key", "maintenance_mode", "enabled", true, "description", "Maint"), Object.class);

        Awaitility.await().atMost(15, TimeUnit.SECONDS).pollInterval(Duration.ofMillis(400))
                .untilAsserted(() -> {
                    ResponseEntity<String> resp = http.getForEntity(searchUrl, String.class);
                    assertThat(resp.getStatusCode().value()).isEqualTo(503);
                    assertThat(resp.getBody()).contains("MAINTENANCE");
                });
    }
}
