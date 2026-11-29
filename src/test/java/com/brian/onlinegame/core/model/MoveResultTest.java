package com.brian.onlinegame.core.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.core.model.MoveResult.Ok;
import com.brian.onlinegame.core.model.MoveResult.Rejected;
import com.brian.onlinegame.core.model.RejectionReason.CommonRejection;

import org.junit.jupiter.api.Test;

class MoveResultTest {

    @Test
    void okHoldsTheNewState() {
        assertThat(new Ok<>("next").state()).isEqualTo("next");
    }

    @Test
    void okRejectsNullState() {
        assertThatThrownBy(() -> new Ok<String>(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("state");
    }

    @Test
    void rejectedHoldsTheReason() {
        assertThat(new Rejected<String>(CommonRejection.GAME_OVER).reason())
                .isEqualTo(CommonRejection.GAME_OVER);
    }

    @Test
    void rejectedRejectsNullReason() {
        assertThatThrownBy(() -> new Rejected<String>(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("reason");
    }

    @Test
    void resultsCompareByValue() {
        assertThat(new Ok<>("a")).isEqualTo(new Ok<>("a")).isNotEqualTo(new Ok<>("b"));
        assertThat(new Rejected<String>(CommonRejection.NOT_YOUR_TURN))
                .isEqualTo(new Rejected<String>(CommonRejection.NOT_YOUR_TURN));
    }

    /**
     * Compiles only because {@code MoveResult} is sealed: the switch has no default branch. If a
     * new kind of result is added, this stops compiling until it is handled.
     */
    @Test
    void switchOverResultIsExhaustive() {
        assertThat(describe(new Ok<>("next"))).isEqualTo("ok: next");
        assertThat(describe(new Rejected<>(CommonRejection.INVALID_SEAT)))
                .isEqualTo("rejected: INVALID_SEAT");
    }

    private static String describe(MoveResult<String> result) {
        return switch (result) {
            case Ok<String>(String state) -> "ok: " + state;
            case Rejected<String>(RejectionReason reason) -> "rejected: " + reason.code();
        };
    }
}
