package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.model.RejectionReason;

/** Reasons a move is rejected that are specific to tic-tac-toe. Codes are the constant names. */
public enum TicTacToeRejection implements RejectionReason {

    /** The square has already been marked. */
    SQUARE_OCCUPIED,

    /** The square is not on the board. */
    OUT_OF_BOUNDS;

    @Override
    public String code() {
        return name();
    }
}
