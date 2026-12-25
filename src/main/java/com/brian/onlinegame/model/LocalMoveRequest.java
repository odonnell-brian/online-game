package com.brian.onlinegame.model;

import com.brian.onlinegame.core.model.Seat;
import com.brian.onlinegame.core.tictactoe.TicTacToeMove;
import com.brian.onlinegame.core.tictactoe.TicTacToeState;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * A move in a local game, along with the whole state it applies to, because the server stores nothing.
 *
 * <p>Validation only rejects requests that cannot be turned into a state. An illegal move, such as a square that is not on the board, is
 * left to the rules. Numbers are boxed so that a missing one is an error instead of silently becoming 0.
 */
public record LocalMoveRequest(
        @NotNull @Size(min = TicTacToeState.NUM_CELLS, max = TicTacToeState.NUM_CELLS, message = "must contain exactly {max} squares")
                List<@NotNull @Valid CellDto> cells,
        @NotNull @PositiveOrZero Integer toMove,
        @NotNull Integer square) {

    public TicTacToeState toState() {
        return new TicTacToeState(cells.stream().map(CellDto::toCell).toList(), new Seat(toMove));
    }

    public TicTacToeMove move() {
        return new TicTacToeMove(square);
    }
}
