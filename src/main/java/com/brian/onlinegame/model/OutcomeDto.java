package com.brian.onlinegame.model;

import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.model.OutcomeReason;
import com.brian.onlinegame.core.model.Seat;

/**
 * A {@link GameOutcome} as flat JSON.
 *
 * @param status whether the game is still going, won, or drawn
 * @param winner the index of the winning seat, or null unless the game was won
 * @param reason the code for how the game ended, or null while it is in progress
 */
public record OutcomeDto(Status status, Integer winner, String reason) {

    public enum Status {
        IN_PROGRESS,
        WIN,
        DRAW
    }

    public static OutcomeDto fromOutcome(GameOutcome outcome) {
        return switch (outcome) {
            case GameOutcome.InProgress() -> new OutcomeDto(Status.IN_PROGRESS, null, null);
            case GameOutcome.Win(Seat winner, OutcomeReason reason) -> new OutcomeDto(Status.WIN, winner.index(), reason.code());
            case GameOutcome.Draw(OutcomeReason reason) -> new OutcomeDto(Status.DRAW, null, reason.code());
        };
    }
}
