/*
 * Simple JPA entity for boolean feature flags.
 * Chose String key (up to 64 chars) to avoid surrogate ID indirection.
 * `updatedAt` maintained via lifecycle callbacks; good enough for ordering.
 */
package com.acme.flags.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "feature_flags")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeatureFlag {
    @Id
    @Column(length = 64)
    private String key; // Natural key: stable across updates, avoids extra join
    @Column(nullable = false)
    private boolean enabled; // Core toggle bit
    @Column(length = 255)
    private String description; // Optional text for UI; not indexed
    @Column(nullable = false)
    private Instant updatedAt = Instant.now(); // Monotonic-ish timestamp for ordering & cache busting

    @PrePersist
    @PreUpdate
    void touch() { // Lightweight audit;
        updatedAt = Instant.now();
    }
}