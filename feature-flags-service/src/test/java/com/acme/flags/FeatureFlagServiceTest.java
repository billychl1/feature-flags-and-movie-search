package com.acme.flags;


import com.acme.flags.domain.FeatureFlag;
import com.acme.flags.repo.FeatureFlagRepository;
import com.acme.flags.service.FeatureFlagService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;


import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;


class FeatureFlagServiceTest {


    private FeatureFlagRepository repo;
    private StringRedisTemplate redis;
    private FeatureFlagService svc;


    @BeforeEach
    void setup() {
        repo = Mockito.mock(FeatureFlagRepository.class);
        redis = Mockito.mock(StringRedisTemplate.class);
        svc = new FeatureFlagService(repo, redis);
    }


    @Test
    void upsertSavesFlag() {
        FeatureFlag f = FeatureFlag.builder().key("dark_mode").enabled(true).description("Dark").build();
        Mockito.when(repo.save(any())).thenReturn(f);
        FeatureFlag saved = svc.upsert(f);
        assertThat(saved.getKey()).isEqualTo("dark_mode");
        assertThat(saved.isEnabled()).isTrue();
    }
}