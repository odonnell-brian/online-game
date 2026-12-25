package com.brian.onlinegame.model;

import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.tictactoe.TicTacToeState;

import java.util.List;

/**
 * Everything the browser needs to draw a local game and send the next move.
 *
 * @param cells the 9 squares, numbered row by row from the top left
 * @param toMove the index of the seat whose turn it is
 * @param outcome whether the game is over, and how it ended
 */
public record LocalGameResponse(List<CellDto> cells, int toMove, OutcomeDto outcome) {

    public static LocalGameResponse from(TicTacToeState state, GameOutcome outcome) {
        return new LocalGameResponse(
                state.cells().stream().map(CellDto::fromCell).toList(), state.toMove().index(), OutcomeDto.fromOutcome(outcome));
    }
}
