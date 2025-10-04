/*
 * Thin Spring Data repository; no custom queries needed yet.
 * Could add derived finders or specifications once targeting/segments exist.
 */
package com.acme.flags.repo;

import com.acme.flags.domain.FeatureFlag;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeatureFlagRepository extends JpaRepository<FeatureFlag, String> {
}