package com.acme.movies;


import com.acme.movies.flags.FlagRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;


class FlagRegistryTest {
    @Test
    void toggles() {
        FlagRegistry reg = new FlagRegistry();
        assertThat(reg.isEnabled("dark_mode")).isFalse();
        reg.apply("dark_mode", true);
        assertThat(reg.isEnabled("dark_mode")).isTrue();
    }
}