package com.acme.movies;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@Testcontainers
class FlagsSseIT {

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.data.redis.host", redis::getHost);
        r.add("spring.data.redis.port", () -> redis.getFirstMappedPort());
        r.add("server.port", () -> 18082); // fixed port for SSE test
        r.add("omdb.api-key", () -> "demo");
        r.add("omdb.base-url", () -> "https://www.omdbapi.com");
    }

    @Autowired
    StringRedisTemplate redisTemplate;

    @Test
    void sseReceivesFlagUpdates() throws Exception {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:18082/flags/stream"))
                .timeout(Duration.ofSeconds(10)).GET().build();

        CompletableFuture<HttpResponse<Stream<String>>> future = client.sendAsync(req, HttpResponse.BodyHandlers.ofLines());

        // Publish a flag update
        redisTemplate.convertAndSend("feature-flags:updates","{\"key\":\"dark_mode\",\"enabled\":true,\"operation\":\"UPSERT\"}");

        HttpResponse<Stream<String>> resp = future.get(5, TimeUnit.SECONDS);
        List<String> lines = resp.body()
                .filter(l -> l.startsWith("data:"))
                .map(l -> l.substring("data:".length()).trim())
                .limit(1)
                .toList();

        assertThat(lines.get(0)).contains("dark_mode");
    }
}