package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.model.Seat;

import java.util.Objects;

/** One square of the board: either empty, or marked by a seat. */
public sealed interface Cell {
    record Empty() implements Cell {}

    record Marked(Seat seat) implements Cell {
        public Marked {
            Objects.requireNonNull(seat, "seat");
        }
    }
}
