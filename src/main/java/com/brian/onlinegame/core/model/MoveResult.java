package com.brian.onlinegame.core.model;

import java.util.Objects;

/**
 * The result of trying to make a move: either the new state, or the reason the move was rejected.
 *
 * <p>Sealed so callers handle both cases; a {@code switch} over a {@code MoveResult} needs no
 * {@code default} branch.
 *
 * @param <S> the game state type
 */
public sealed interface MoveResult<S> {

    /**
     * The move was legal.
     *
     * @param state the state after the move
     */
    record Ok<S>(S state) implements MoveResult<S> {
        public Ok {
            Objects.requireNonNull(state, "state");
        }
    }

    /**
     * The move was not allowed. The state is unchanged, and the caller already holds it.
     *
     * @param reason why the move was rejected
     */
    record Rejected<S>(RejectionReason reason) implements MoveResult<S> {
        public Rejected {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
