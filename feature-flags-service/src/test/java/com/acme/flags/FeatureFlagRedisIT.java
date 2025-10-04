package com.acme.flags;

import com.acme.flags.domain.FeatureFlag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class FeatureFlagRedisIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("flags").withUsername("flags").withPassword("flags");
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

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

    private ArrayBlockingQueue<String> messages;

    @BeforeEach
    void setupSubscriber() {
        messages = new ArrayBlockingQueue<>(5);
        var conn = redisTemplate.getConnectionFactory().getConnection();
        conn.subscribe((MessageListener) (Message m, byte[] pattern) -> {
            messages.offer(new String(m.getBody()));
        }, "feature-flags:updates".getBytes());
    }

    @Test
    void creatingFlagPublishesEvent() throws Exception {
        FeatureFlag f = new FeatureFlag("test_flag", true, "desc", null);
        ResponseEntity<FeatureFlag> created = http.postForEntity("/flags", f, FeatureFlag.class);
        assertThat(created.getBody().getKey()).isEqualTo("test_flag");

        String msg = messages.poll(5, TimeUnit.SECONDS);
        assertThat(msg).contains("test_flag").contains("UPSERT");
    }

    @Test
    void togglingFlagPublishesEvent() throws Exception {
        FeatureFlag f = new FeatureFlag("toggle_flag", false, "desc", null);
        http.postForEntity("/flags", f, FeatureFlag.class);

        http.put("/flags/toggle_flag/enable", null);


        String msgUpsert = messages.poll(5, TimeUnit.SECONDS);
        assertThat(msgUpsert).contains("toggle_flag").contains("UPSERT");
        String msgToggle = messages.poll(5, TimeUnit.SECONDS);
        assertThat(msgToggle).contains("toggle_flag").contains("TOGGLE");
    }

    @Test
    void deletingFlagPublishesEvent() throws Exception {
        FeatureFlag f = new FeatureFlag("delete_flag", true, "desc", null);
        http.postForEntity("/flags", f, FeatureFlag.class);

        http.delete("/flags/delete_flag");


        String msgUpsert = messages.poll(5, TimeUnit.SECONDS);
        assertThat(msgUpsert).contains("delete_flag").contains("UPSERT");
        String msgDelete = messages.poll(5, TimeUnit.SECONDS);
        assertThat(msgDelete).contains("delete_flag").contains("DELETE");
    }
}