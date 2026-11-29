package com.brian.onlinegame.core.model;

/**
 * Why a move was rejected.
 *
 * <p>Reasons shared by every game (such as moving out of turn) live in one common enum, and each
 * game adds its own enum for rule-specific reasons (for example {@code SQUARE_OCCUPIED} for
 * tic-tac-toe). Not sealed on purpose: sealing would make the core list, and so depend on, every
 * game's reasons.
 *
 * <p>The platform treats reasons as opaque: it sends {@link #code()} to the client without
 * branching on it.
 */
public interface RejectionReason {

    /**
     * A short, stable identifier for clients, such as {@code "NOT_YOUR_TURN"}. Treat it as part of
     * the API: renaming it breaks clients.
     */
    String code();

    /**
     * Rejection reasons that apply to every game. Game-specific reasons belong in that game's own
     * enum. Codes are the constant names.
     */
    enum CommonRejection implements RejectionReason {

        /** The seat is valid for this game, but it is another seat's turn. */
        NOT_YOUR_TURN,

        /** The game has already been won or drawn, so no more moves are allowed. */
        GAME_OVER,

        /** The seat is not part of this game, for example seat 2 in a two-player game. */
        INVALID_SEAT;

        /** Returns the constant name, such as {@code "NOT_YOUR_TURN"}. */
        @Override
        public String code() {
            return name();
        }
    }
}
