import { useEffect, useState } from "react";
import { LocalGameState } from "../types/localGameTypes";
import { Board } from "./Board";
import { GameStatus } from "./GameStatus";
import { localGameApi } from "../api/localGameApi";

function errorMessage(err: unknown): string {
  return err instanceof Error ? err.message : "Something went wrong";
}

/** A two-player game on one screen. The server applies every move. */
export function LocalGame() {
  const [game, setGame] = useState<LocalGameState | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState<boolean>(false);
  const boardDisabled = loading || game?.outcome.status !== "IN_PROGRESS";

  const handleApiCall = (call: () => Promise<LocalGameState>) => {
    setLoading(true);
    setError(null);
    call().then(setGame).catch(err => setError(errorMessage(err))).finally(() => setLoading(false))
  }

  const startNewGame = () => {
    handleApiCall(() => localGameApi.newGame());
  };

  const handleSquareClick = (square: number) => {
    if (!game) return;
    handleApiCall(() => localGameApi.move(game, square));
  };

  useEffect(() => {
    startNewGame();
  }, []);

  return (
    <section>
      <h2>Local game</h2>
      {game && (
        <>
          <GameStatus game={game} />
          <Board
            cells={game.cells}
            onSquareClick={handleSquareClick}
            disabled={boardDisabled}
          />
        </>
      )}
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      <button type="button" onClick={startNewGame} disabled={loading}>
        New game
      </button>
    </section>
  );
}
