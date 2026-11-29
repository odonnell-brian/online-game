package com.brian.onlinegame.core.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.brian.onlinegame.core.model.RejectionReason.CommonRejection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RejectionReasonTest {

    @ParameterizedTest
    @EnumSource(CommonRejection.class)
    void commonRejectionCodeIsTheConstantName(CommonRejection reason) {
        assertThat(reason.code()).isEqualTo(reason.name());
    }

    /**
     * Codes are part of the API: clients match on them. This test fails if a constant is renamed or
     * removed, so the change is deliberate rather than accidental.
     */
    @Test
    void commonRejectionCodesAreStable() {
        assertThat(CommonRejection.values())
                .extracting(RejectionReason::code)
                .containsExactlyInAnyOrder("NOT_YOUR_TURN", "GAME_OVER", "INVALID_SEAT");
    }
}
