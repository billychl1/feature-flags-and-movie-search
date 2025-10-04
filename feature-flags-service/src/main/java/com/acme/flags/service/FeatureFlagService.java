/*
 * Core domain service wrapping persistence + Redis publication.
 * Publishes minimal JSON events; intentionally no versioning to keep demo lean.
 * Potential enhancement: transactional outbox pattern for stronger guarantees.
 */
package com.acme.flags.service;

import com.acme.flags.domain.FeatureFlag;
import com.acme.flags.repo.FeatureFlagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FeatureFlagService {
    private final FeatureFlagRepository repo;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper = new ObjectMapper();
    private static final String CHANNEL = "feature-flags:updates";

    @Transactional
    public FeatureFlag upsert(FeatureFlag f) {
        FeatureFlag saved = repo.save(f); // save() covers both insert + update due to natural key
        publish(saved, "UPSERT"); // Fire-and-forget: if publish fails we currently surface 500
        return saved;
    }

    @Transactional
    public FeatureFlag setEnabled(String key, boolean enabled) {
        FeatureFlag f = repo.findById(key).orElseThrow(); // 404 bubbles via DefaultHandler
        f.setEnabled(enabled); // Mutate managed entity -> dirty tracking persists
        publish(f, "TOGGLE"); // Same event schema; client interprets by operation
        return repo.save(f); // Explicit save for clarity (flush boundaries)
    }

    @Transactional
    public void delete(String key) {
        if (!repo.existsById(key)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "FeatureFlag not found");
        }
        repo.deleteById(key);
        publish(new FeatureFlag(key, false, null, Instant.now()), "DELETE"); // Emit tombstone so consumers clear
    }

    private void publish(FeatureFlag f, String op) {
        try {
            String json = mapper.writeValueAsString(new FlagEvent(f.getKey(), f.isEnabled(), op, Instant.now().toString())); // Serialize minimal envelope
            redis.convertAndSend(CHANNEL, json); // Best-effort; no retry/backoff
        } catch (Exception e) {
            throw new RuntimeException(e); // Propagate so caller knows publish failed (at cost of atomicity)
        }
    }

    public record FlagEvent(String key, boolean enabled, String operation, String at) {
    }
}