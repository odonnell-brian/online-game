package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.model.Seat;

import java.util.List;
import java.util.Objects;

/**
 * A snapshot of a tic-tac-toe game: the board and whose turn it is.
 *
 * @param cells the 9 squares, numbered row by row from the top left
 * @param toMove the seat whose turn it is
 */
public record TicTacToeState(List<Cell> cells, Seat toMove) {
    /** The number of squares on the board. */
    public static final int NUM_CELLS = 9;

    public TicTacToeState {
        Objects.requireNonNull(cells, "cells");
        Objects.requireNonNull(toMove, "toMove");

        cells = List.copyOf(cells);
        if (cells.size() != NUM_CELLS)
            throw new IllegalArgumentException(
                    "Exactly %d cells required; received %d".formatted(NUM_CELLS, cells.size()));
    }
}
