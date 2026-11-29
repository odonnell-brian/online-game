package com.brian.onlinegame.core.model;

/**
 * Why a game ended. Each game defines its own enum implementing this interface (for example
 * {@code THREE_IN_A_ROW} and {@code BOARD_FULL} for tic-tac-toe, later {@code CHECKMATE} and
 * {@code STALEMATE} for chess), so the shared core never needs to know every game's endings.
 *
 * <p>The platform treats reasons as opaque: it stores and sends {@link #code()} without branching
 * on it.
 */
public interface OutcomeReason {

    /**
     * A short, stable identifier for clients and storage, such as {@code "THREE_IN_A_ROW"}. Treat it
     * as part of the API: renaming it breaks clients and stored games.
     */
    String code();
}
