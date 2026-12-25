package com.brian.onlinegame.core.tictactoe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.core.model.Seat;

import org.junit.jupiter.api.Test;

class CellTest {

    @Test
    void markedCellsAreEqualOnlyForTheSameSeat() {
        assertThat(new Cell.Marked(new Seat(0))).isEqualTo(new Cell.Marked(new Seat(0)));
        assertThat(new Cell.Marked(new Seat(0))).isNotEqualTo(new Cell.Marked(new Seat(1)));
    }

    @Test
    void markedCellNeedsASeat() {
        assertThatThrownBy(() -> new Cell.Marked(null)).isInstanceOf(NullPointerException.class);
    }
}
