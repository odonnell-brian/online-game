package com.brian.onlinegame.core.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SeatTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 7})
    void acceptsNonNegativeIndex(int index) {
        assertThat(new Seat(index).index()).isEqualTo(index);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void rejectsNegativeIndex(int index) {
        assertThatThrownBy(() -> new Seat(index))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(String.valueOf(index));
    }

    @Test
    void seatsWithSameIndexAreEqual() {
        assertThat(new Seat(1)).isEqualTo(new Seat(1)).hasSameHashCodeAs(new Seat(1));
        assertThat(new Seat(0)).isNotEqualTo(new Seat(1));
    }
}
