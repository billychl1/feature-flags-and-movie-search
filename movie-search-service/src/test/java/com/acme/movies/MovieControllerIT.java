package com.acme.movies;

import org.junit.jupiter.api.BeforeEach;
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
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.extension.RegisterExtension;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MovieControllerIT {
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    @RegisterExtension
    static WireMockExtension omdb = WireMockExtension.newInstance().options(
            com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig().dynamicPort()
    ).build();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.data.redis.host", redis::getHost);
        r.add("spring.data.redis.port", () -> redis.getFirstMappedPort());
        r.add("omdb.api-key", () -> "demo");
        r.add("omdb.base-url", omdb::baseUrl);
    }

    @Autowired
    TestRestTemplate http;
    @Autowired
    StringRedisTemplate redisTemplate;

    @BeforeEach
    void disableMaintenanceMode() {
        redisTemplate.convertAndSend("feature-flags:updates", "{\"key\":\"maintenance_mode\",\"enabled\":false,\"operation\":\"UPSERT\"}");
    }

    @Test
    void searchDelegatesToOmdb() {
        omdb.stubFor(WireMock.get(WireMock.urlPathEqualTo("/"))
                .withQueryParam("apikey", WireMock.equalTo("demo"))
                .withQueryParam("s", WireMock.equalTo("Matrix"))
                .willReturn(WireMock.aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"Search\":[{\"Title\":\"The Matrix\",\"Year\":\"1999\"}]}")));

        ResponseEntity<String> res = http.getForEntity("/search?title=Matrix", String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("The Matrix");
    }

    @Test
    void omdbErrorIsPropagated() {
        omdb.stubFor(WireMock.get(WireMock.urlPathEqualTo("/"))
                .willReturn(WireMock.aResponse().withStatus(500)));

        ResponseEntity<String> res = http.getForEntity("/search?title=Fail", String.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void maintenanceReturns503() {
        redisTemplate.convertAndSend("feature-flags:updates", "{\"key\":\"maintenance_mode\",\"enabled\":true,\"operation\":\"UPSERT\"}");
        ResponseEntity<String> r = http.getForEntity("/search?title=Batman", String.class);
        assertThat(r.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

}