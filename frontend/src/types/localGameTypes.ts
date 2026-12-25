// These mirror the backend's DTOs and must be kept in sync with them by hand.

/** A seat's index: 0, 1, and so on. */
export type Seat = number;

/** One square. `seat` is the seat that marked it, or null if it is empty. */
export interface Cell {
  seat: Seat | null;
}

/**
 * Whether the game is over, and how it ended. Checking `status` tells the
 * compiler which case it has, so `winner` can only be read after a win.
 */
export type Outcome =
  | { status: "IN_PROGRESS"; winner: null; reason: null }
  | { status: "WIN"; winner: Seat; reason: string }
  | { status: "DRAW"; winner: null; reason: string };

export interface LocalGameState {
  /** The 9 squares, row by row from the top left. */
  cells: Cell[];
  toMove: Seat;
  outcome: Outcome;
}
