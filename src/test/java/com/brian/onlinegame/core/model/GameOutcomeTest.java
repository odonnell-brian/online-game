package com.brian.onlinegame.core.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.core.model.GameOutcome.Draw;
import com.brian.onlinegame.core.model.GameOutcome.InProgress;
import com.brian.onlinegame.core.model.GameOutcome.Win;

import org.junit.jupiter.api.Test;

class GameOutcomeTest {

    /** Stand-in for a game's own outcome reasons. */
    private enum TestReason implements OutcomeReason {
        LINE,
        FULL;

        @Override
        public String code() {
            return name();
        }
    }

    @Test
    void inProgressIsNotFinished() {
        assertThat(new InProgress().isFinished()).isFalse();
    }

    @Test
    void winIsFinished() {
        assertThat(new Win(new Seat(0), TestReason.LINE).isFinished()).isTrue();
    }

    @Test
    void drawIsFinished() {
        assertThat(new Draw(TestReason.FULL).isFinished()).isTrue();
    }

    @Test
    void inProgressInstancesAreEqual() {
        assertThat(new InProgress()).isEqualTo(new InProgress());
    }

    @Test
    void winsCompareByWinnerAndReason() {
        assertThat(new Win(new Seat(1), TestReason.LINE))
                .isEqualTo(new Win(new Seat(1), TestReason.LINE))
                .isNotEqualTo(new Win(new Seat(0), TestReason.LINE));
    }

    @Test
    void winRejectsNullWinner() {
        assertThatThrownBy(() -> new Win(null, TestReason.LINE))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("winner");
    }

    @Test
    void winRejectsNullReason() {
        assertThatThrownBy(() -> new Win(new Seat(0), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("reason");
    }

    @Test
    void drawRejectsNullReason() {
        assertThatThrownBy(() -> new Draw(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("reason");
    }

    @Test
    void reasonCodeIsAvailableThroughTheOutcome() {
        assertThat(new Draw(TestReason.FULL).reason().code()).isEqualTo("FULL");
    }

    /**
     * Compiles only because {@code GameOutcome} is sealed: the switch has no default branch. If a
     * new kind of outcome is added, this stops compiling until it is handled.
     */
    @Test
    void switchOverOutcomeIsExhaustive() {
        assertThat(describe(new InProgress())).isEqualTo("in progress");
        assertThat(describe(new Win(new Seat(1), TestReason.LINE))).isEqualTo("seat 1 won: LINE");
        assertThat(describe(new Draw(TestReason.FULL))).isEqualTo("draw: FULL");
    }

    private static String describe(GameOutcome outcome) {
        return switch (outcome) {
            case InProgress() -> "in progress";
            case Win(Seat winner, OutcomeReason reason) ->
                    "seat " + winner.index() + " won: " + reason.code();
            case Draw(OutcomeReason reason) -> "draw: " + reason.code();
        };
    }
}
