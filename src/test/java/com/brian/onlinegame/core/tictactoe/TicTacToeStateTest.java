package com.brian.onlinegame.core.tictactoe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.core.model.Seat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

class TicTacToeStateTest {

    private static final Seat FIRST = new Seat(0);

    @Test
    void keepsTheCellsAndSeatToMove() {
        TicTacToeState state = new TicTacToeState(emptyCells(9), FIRST);

        assertThat(state.cells()).isEqualTo(emptyCells(9));
        assertThat(state.toMove()).isEqualTo(FIRST);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 8, 10})
    void rejectsABoardWithoutExactlyNineCells(int size) {
        assertThatThrownBy(() -> new TicTacToeState(emptyCells(size), FIRST))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void changingTheOriginalListDoesNotChangeTheState() {
        List<Cell> cells = emptyCells(9);
        TicTacToeState state = new TicTacToeState(cells, FIRST);

        cells.set(0, new Cell.Marked(FIRST));

        assertThat(state.cells().get(0)).isEqualTo(new Cell.Empty());
    }

    @Test
    void cellsCannotBeChangedThroughTheState() {
        TicTacToeState state = new TicTacToeState(emptyCells(9), FIRST);

        assertThatThrownBy(() -> state.cells().set(0, new Cell.Marked(FIRST)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejectsNulls() {
        List<Cell> withNullCell = emptyCells(9);
        withNullCell.set(4, null);

        assertThatThrownBy(() -> new TicTacToeState(null, FIRST))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new TicTacToeState(withNullCell, FIRST))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new TicTacToeState(emptyCells(9), null))
                .isInstanceOf(NullPointerException.class);
    }

    /** A changeable list, so tests can try to modify it. */
    private static List<Cell> emptyCells(int count) {
        return new ArrayList<>(Collections.nCopies(count, new Cell.Empty()));
    }
}
