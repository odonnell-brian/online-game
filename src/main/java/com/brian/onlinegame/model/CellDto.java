package com.brian.onlinegame.model;

import com.brian.onlinegame.core.model.Seat;
import com.brian.onlinegame.core.tictactoe.Cell;

import jakarta.validation.constraints.PositiveOrZero;

/**
 * One square as JSON. A flat stand-in for {@link Cell}, which is sealed and so would need type information in the JSON.
 *
 * @param seat the index of the seat that marked the square, or null if it is empty
 */
public record CellDto(@PositiveOrZero Integer seat) {

    public static CellDto fromCell(Cell cell) {
        return switch (cell) {
            case Cell.Empty() -> new CellDto(null);
            case Cell.Marked(Seat seat) -> new CellDto(seat.index());
        };
    }

    public Cell toCell() {
        return seat == null ? new Cell.Empty() : new Cell.Marked(new Seat(seat));
    }
}
