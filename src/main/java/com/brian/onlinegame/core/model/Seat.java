package com.brian.onlinegame.core.model;

/**
 * A player's position at the game table, numbered from 0 in turn order.
 *
 * <p>Seats are game-agnostic: what a seat is called (X or O, white or black) is a display concern
 * for each game. An index rather than a fixed enum keeps the platform open to games with more
 * than two players.
 *
 * @param index the seat number, starting at 0
 */
public record Seat(int index) {

    /**
     * @throws IllegalArgumentException if {@code index} is negative
     */
    public Seat {
        if (index < 0) {
            throw new IllegalArgumentException("Seat index must not be negative: " + index);
        }
    }
}
