package com.brian.onlinegame.core.tictactoe;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Pins the codes that clients match on and storage keeps, so a rename cannot slip through. */
class TicTacToeReasonCodesTest {

    @Test
    void rejectionCodesAreStable() {
        assertThat(TicTacToeRejection.values())
                .extracting(TicTacToeRejection::code)
                .containsExactlyInAnyOrder("SQUARE_OCCUPIED", "OUT_OF_BOUNDS");
    }

    @Test
    void outcomeCodesAreStable() {
        assertThat(TicTacToeOutcome.values())
                .extracting(TicTacToeOutcome::code)
                .containsExactlyInAnyOrder("THREE_IN_A_ROW", "BOARD_FULL");
    }
}
