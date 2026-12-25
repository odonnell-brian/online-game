package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.model.OutcomeReason;

/** The ways a game of tic-tac-toe can end. Codes are the constant names. */
public enum TicTacToeOutcome implements OutcomeReason {

    /** A seat holds a full row, column, or diagonal. */
    THREE_IN_A_ROW,

    /** Every square is marked and nobody has three in a row. */
    BOARD_FULL;

    @Override
    public String code() {
        return name();
    }
}
