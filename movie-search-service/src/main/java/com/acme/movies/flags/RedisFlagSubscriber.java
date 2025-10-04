/*
 * Redis subscription + bootstrap + SSE broadcasting.
 * Chose simple pub/sub instead of durable stream to match exercise scope.
 * Broadcasts full snapshot for idempotency; trades a little bandwidth for simplicity.
 */
package com.acme.movies.flags;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@RequiredArgsConstructor
public class RedisFlagSubscriber implements MessageListener, InitializingBean {
    private final StringRedisTemplate redis;
    private final FlagRegistry registry;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Broadcaster broadcaster = new Broadcaster();
    private static final String CHANNEL = "feature-flags:updates";
    @Value("${app.flags.bootstrap-url:http://localhost:8081/flags}")
    String bootstrapUrl;


    @Override
    public void afterPropertiesSet() {
        // Subscribe to Redis channel (no reconnection strategy for demo scope)
        redis.getConnectionFactory().getConnection().subscribe(this::onMessage, CHANNEL.getBytes());

        // One-shot bootstrap of existing flags
        try {
            var client = HttpClient.newHttpClient();
            var request = HttpRequest.newBuilder(URI.create(bootstrapUrl))
                    .timeout(java.time.Duration.ofSeconds(10))
                    .header("Accept", "application/json")
                    .build();

            var response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) { // Happy path: prime registry
                var list = mapper.readValue(response.body(), new TypeReference<List<Map<String, Object>>>() {});

                list.forEach(flagMap -> { // Minimal extraction; trusting upstream schema
                    String key = (String) flagMap.get("key");
                    Boolean enabled = (Boolean) flagMap.get("enabled");
                    registry.apply(key, enabled);
                });

                // Broadcast initial state to SSE clients
                var snapshot = registry.snapshot(); // Broadcast initial state
                broadcaster.broadcast(snapshot);
            } else {
                System.err.println("Failed to bootstrap flags - HTTP " + response.statusCode() + ": " + response.body());
            }

        } catch (java.net.ConnectException e) {
            System.err.println("Cannot connect to feature-flags-service at " + bootstrapUrl + " - " + e.getMessage());
        } catch (java.net.UnknownHostException e) {
            System.err.println("Cannot resolve hostname: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Failed to bootstrap flags from " + bootstrapUrl + ": " + e.getMessage());
            e.printStackTrace();
        }
    }


    public void onMessage(Message msg, byte[] pattern) {
        try {
            var event = mapper.readValue(msg.getBody(), Map.class); // Dynamic parse keeps event format flexible
            String key = (String) event.get("key");
            boolean enabled = Boolean.TRUE.equals(event.get("enabled"));
            String op = (String) event.get("operation");

            if ("DELETE".equals(op)) { // Tombstone -> treat as disabled
                enabled = false;
            }

            registry.apply(key, enabled); // Idempotent update (duplicate events harmless)
            var snapshot = registry.snapshot(); // Full snapshot -> clients self-heal if they missed events
            broadcaster.broadcast(snapshot);


        } catch (Exception e) {
            System.err.println("Failed to process Redis flag update: " + e.getMessage());
            e.printStackTrace();
        }
    }


    public Broadcaster getBroadcaster() {
        return broadcaster;
    }


    public static class Broadcaster {
        private final List<SseEmitter> clients = new CopyOnWriteArrayList<>();

        public SseEmitter register() {
            var em = new SseEmitter(Long.valueOf(0L)); // No timeout -> relies on client disconnect
            clients.add(em);
            em.onCompletion(() -> clients.remove(em));
            em.onTimeout(() -> clients.remove(em));
            return em;
        }

        public void broadcast(Object payload) {
            var dead = new ArrayList<SseEmitter>(); // Collect stale emitters to prune

            for (var em : clients) {
                try {
                    em.send(SseEmitter.event().name("flags").data(payload)); // Single event name for simplicity
                } catch (Exception e) {
                    System.err.println("Failed to send to SSE client: " + e.getMessage());
                    dead.add(em);
                }
            }
            clients.removeAll(dead);
        }

        public int getClientCount() {
            return clients.size();
        }
    }
}