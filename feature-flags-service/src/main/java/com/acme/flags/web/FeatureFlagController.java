/*
 * REST layer: thin delegation to service/repo.
 * Exposed separate enable/disable endpoints for clarity & easier UI wiring.
 */
package com.acme.flags.web;

import com.acme.flags.domain.FeatureFlag;
import com.acme.flags.repo.FeatureFlagRepository;
import com.acme.flags.service.FeatureFlagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/flags")
@RequiredArgsConstructor
public class FeatureFlagController {
    private final FeatureFlagService svc;
    private final FeatureFlagRepository repo;

    @GetMapping
    public List<FeatureFlag> all() {
        return repo.findAll();
    }

    @GetMapping("/{key}")
    public FeatureFlag one(@PathVariable String key) {
        return repo.findById(key)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "FeatureFlag not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeatureFlag create(@RequestBody FeatureFlag f) {
        return svc.upsert(f);
    }

    @PutMapping("/{key}")
    public FeatureFlag update(@PathVariable String key, @RequestBody FeatureFlag f) {
        f.setKey(key); // Enforce path key authority over body
        return svc.upsert(f); // Upsert semantics keeps API small
    }

    @PutMapping("/{key}/enable")
    public FeatureFlag enable(@PathVariable String key) {
        return svc.setEnabled(key, true); // Separate verbs make UI intent explicit
    }

    @PutMapping("/{key}/disable")
    public FeatureFlag disable(@PathVariable String key) {
        return svc.setEnabled(key, false); // Mirrors /enable for symmetry
    }

    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String key) {
        svc.delete(key);
    }
}