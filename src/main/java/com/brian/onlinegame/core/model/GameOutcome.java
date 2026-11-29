package com.brian.onlinegame.core.model;

import java.util.Objects;

/**
 * The state of a game as decided by its rules: still going, won by a seat, or drawn.
 *
 * <p>Sealed so the kinds of outcome stay fixed and every {@code switch} over an outcome is
 * exhaustive. Games add their own endings through {@link OutcomeReason}, not new cases here.
 *
 * <p>Only covers endings the board decides (three in a row, checkmate, stalemate, ...). Platform
 * endings such as resignation, timeouts, and forfeits are handled outside the rules.
 */
public sealed interface GameOutcome {

    /** True once the game has ended, whether by a win or a draw. */
    default boolean isFinished() {
        return !(this instanceof InProgress);
    }

    /** The game has not ended yet. */
    record InProgress() implements GameOutcome {}

    /**
     * One seat has won.
     *
     * @param winner the winning seat
     * @param reason how the game was won, such as three in a row or checkmate
     */
    record Win(Seat winner, OutcomeReason reason) implements GameOutcome {
        public Win {
            Objects.requireNonNull(winner, "winner");
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * The game ended with no winner.
     *
     * @param reason why the game was drawn, such as a full board or stalemate
     */
    record Draw(OutcomeReason reason) implements GameOutcome {
        public Draw {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
