/*
 * In-memory flag store. Intentionally lock-free (ConcurrentHashMap).
 * A full snapshot is cheap (copy-of) for small flag counts (< few hundred) in this demo.
 */
package com.acme.movies.flags;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.Map;

@Component
public class FlagRegistry {
    private final ConcurrentMap<String, Boolean> flags = new ConcurrentHashMap<>(); // Lock-free operations for small flag set

    public boolean isEnabled(String key) {
        return flags.getOrDefault(key, false); // Default false = opt-in features
    }

    public void apply(String key, boolean enabled) {
        flags.put(key, enabled); // Idempotent upsert
    }

    public Map<String, Boolean> snapshot() {
        return Map.copyOf(flags); // Defensive copy against accidental mutation
    }
}