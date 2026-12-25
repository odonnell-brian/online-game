import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { localGameApi } from "../api/localGameApi";
import { makeLocalGame } from "../test/fixtures";
import { LocalGame } from "./LocalGame";
import { LocalGameState } from "../types/localGameTypes";

vi.mock("../api/localGameApi", () => ({
  localGameApi: { newGame: vi.fn(), move: vi.fn() },
}));

const newGame = vi.mocked(localGameApi.newGame);
const move = vi.mocked(localGameApi.move);

const emptyGame = makeLocalGame();
const afterFirstMove = makeLocalGame({
  cells: emptyGame.cells.map((cell, square) => (square === 4 ? { seat: 0 } : cell)),
  toMove: 1,
});

describe("LocalGame", () => {
  beforeEach(() => {
    newGame.mockReset().mockResolvedValue(emptyGame);
    move.mockReset().mockResolvedValue(afterFirstMove);
  });

  it("shows the board from newGame", async () => {
    render(<LocalGame />);

    expect(await screen.findAllByRole("button", { name: /^Square/ })).toHaveLength(9);
    expect(screen.getByRole("status")).toHaveTextContent("X to move");
  });

  it("shows the board the server returned after a click", async () => {
    render(<LocalGame />);

    await userEvent.click(await screen.findByRole("button", { name: "Square 5, empty" }));

    expect(await screen.findByRole("button", { name: "Square 5, X" })).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent("O to move");
    expect(move).toHaveBeenCalledWith(emptyGame, 4);
  });

  it("shows a rejected move's error, keeps the board, and allows another move", async () => {
    move.mockRejectedValueOnce(new Error("Move rejected: SQUARE_OCCUPIED"));
    render(<LocalGame />);

    await userEvent.click(await screen.findByRole("button", { name: "Square 5, empty" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Move rejected: SQUARE_OCCUPIED");

    await userEvent.click(screen.getByRole("button", { name: "Square 5, empty" }));

    expect(await screen.findByRole("button", { name: "Square 5, X" })).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("can start a game after the first load fails", async () => {
    newGame.mockReset().mockRejectedValueOnce(new Error("Request failed (500)"));
    newGame.mockResolvedValue(emptyGame);
    render(<LocalGame />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Request failed (500)");

    await userEvent.click(screen.getByRole("button", { name: "New game" }));

    expect(await screen.findAllByRole("button", { name: /^Square/ })).toHaveLength(9);
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("disables the board once the game is over", async () => {
    newGame.mockResolvedValue(
      makeLocalGame({ outcome: { status: "WIN", winner: 1, reason: "THREE_IN_A_ROW" } }),
    );
    render(<LocalGame />);

    expect(await screen.findByRole("status")).toHaveTextContent("O wins");
    for (const square of screen.getAllByRole("button", { name: /^Square/ })) {
      expect(square).toBeDisabled();
    }
  });

  it("disables the board while a request is in flight", async () => {
    let resolvePromise!: (value: LocalGameState) => void;

    const deferredPromise = new Promise<LocalGameState>((resolve) => {
      resolvePromise = resolve;
    });
    move.mockReset().mockImplementationOnce((state, square) => deferredPromise);
    render(<LocalGame />);

    await screen.findByRole("button", { name: "Square 5, empty" });

    const newGameButton = screen.getByRole("button", { name: "New game" });
    expect(newGameButton).toBeEnabled();

    await userEvent.click(screen.getByRole("button", { name: "Square 5, empty" }));
    expect(newGameButton).toBeDisabled();

    let board = screen.findAllByRole("button", { name: /^Square/ });
    (await board).forEach(square => expect(square).toBeDisabled());

    resolvePromise(afterFirstMove);
    await waitFor(() => expect(newGameButton).toBeEnabled());
    board = screen.findAllByRole("button", { name: /^Square/ });
    (await board).forEach(square => expect(square).toBeEnabled());
  });
});
