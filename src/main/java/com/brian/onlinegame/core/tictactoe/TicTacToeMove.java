package com.brian.onlinegame.core.tictactoe;

/**
 * A request to mark one square.
 *
 * <p>Deliberately not validated here: an out-of-range square is a player's mistake, so {@link TicTacToeRules} rejects it with {@link
 * TicTacToeRejection#OUT_OF_BOUNDS} instead of throwing.
 *
 * @param square the square to mark, 0 to 8, numbered row by row from the top left
 */
public record TicTacToeMove(int square) {}
