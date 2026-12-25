import { Cell } from "../types/localGameTypes";
import { SEAT_LABELS } from "./ticTacToeLabels";

interface BoardProps {
  cells: Cell[];
  onSquareClick: (square: number) => void;
  disabled: boolean;
}

/**
 * Draws the board and reports clicks. Marked squares stay clickable, because
 * only the server decides whether a move is legal.
 */
export function Board({ cells, onSquareClick, disabled }: BoardProps) {
  return (
    <div className="board" role="group" aria-label="Board">
      {cells.map((cell, square) => {
        const mark = cell.seat === null ? null : SEAT_LABELS[cell.seat];

        return (
          <button
            // Squares never move, so the index is a stable key.
            key={square}
            type="button"
            className="square"
            aria-label={`Square ${square + 1}, ${mark ?? "empty"}`}
            disabled={disabled}
            onClick={() => onSquareClick(square)}
          >
            {mark}
          </button>
        );
      })}
    </div>
  );
}
