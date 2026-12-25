import { LocalGameState } from "../types/localGameTypes";
import { SEAT_LABELS } from "./ticTacToeLabels";

interface GameStatusProps {
  game: LocalGameState;
}

/** Says whose turn it is, or how the game ended. */
export function GameStatus({ game }: GameStatusProps) {
  return <p role="status">{statusText(game)}</p>;
}

function statusText({ outcome, toMove }: LocalGameState): string {
  switch (outcome.status) {
    case "IN_PROGRESS":
      return `${SEAT_LABELS[toMove]} to move`;
    case "WIN":
      return `${SEAT_LABELS[outcome.winner]} wins`;
    case "DRAW":
      return "Draw";
  }
}
