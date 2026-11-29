package com.brian.onlinegame.core;

import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.model.MoveResult;
import com.brian.onlinegame.core.model.Seat;

/**
 * The rules of one game, independent of networking, persistence, and frameworks.
 *
 * <p>Implementations must be stateless and side-effect free: every method is a pure function of
 * its arguments, so the same instance can be shared by every game in progress. States are
 * immutable, and {@link #apply} returns a new state instead of changing the one it was given.
 *
 * <p>The rules only decide endings the board determines (a win, a stalemate, ...). Platform events
 * such as resignation, timeouts, and forfeits are handled by the caller.
 *
 * @param <S> the game state, an immutable snapshot of everything needed to continue the game,
 *     including whose turn it is
 * @param <M> a single move, as sent by a player
 */
public interface GameRules<S, M> {

    /** The fewest players needed to start a game. */
    int minPlayers();

    /** The most players a game can hold. Never less than {@link #minPlayers()}. */
    int maxPlayers();

    /** The state at the start of a game, before anyone has moved. */
    S initialState();

    /**
     * Validates {@code move} for the player in {@code seat} and, if it is legal, applies it.
     *
     * <p>Illegal moves are an expected result, not an error, so they are returned as {@link
     * MoveResult.Rejected} rather than thrown.
     *
     * @param state the current state; not modified
     * @param move the move to make
     * @param seat the seat of the player making the move
     * @return {@link MoveResult.Ok} with the new state, or {@link MoveResult.Rejected} with the
     *     reason the move is not allowed
     */
    MoveResult<S> apply(S state, M move, Seat seat);

    /**
     * Whether the game in {@code state} is still going, won, or drawn.
     *
     * @param state the state to evaluate; not modified
     * @return the outcome decided by the board alone
     */
    GameOutcome outcome(S state);
}
