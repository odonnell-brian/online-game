package com.brian.onlinegame.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class UsernamesTest {

    @Test
    void normalizeLowercases() {
        assertThat(Usernames.normalize("Brian_42")).isEqualTo("brian_42");
    }

    @Test
    void normalizeIgnoresTheServerLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertThat(Usernames.normalize("BRIAN")).isEqualTo("brian");
        } finally {
            Locale.setDefault(original);
        }
    }
}
