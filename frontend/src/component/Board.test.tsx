import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { Board } from "./Board";
import { makeLocalGame } from "../test/fixtures";

const emptyCells = makeLocalGame().cells;
const markedCells = emptyCells.map((cell, square) => {
  if (square === 0) return { seat: 0 };
  if (square === 4) return { seat: 1 };
  return cell;
});

describe("Board", () => {
  it("draws nine squares with each seat's mark", () => {
    render(<Board cells={markedCells} onSquareClick={() => {}} disabled={false} />);

    expect(screen.getAllByRole("button")).toHaveLength(9);
    expect(screen.getByRole("button", { name: "Square 1, X" })).toHaveTextContent("X");
    expect(screen.getByRole("button", { name: "Square 5, O" })).toHaveTextContent("O");
    expect(screen.getByRole("button", { name: "Square 9, empty" })).toBeEmptyDOMElement();
  });

  it("calls onSquareClick with the square's index, counted from 0", async () => {
    const onSquareClick = vi.fn();
    render(<Board cells={emptyCells} onSquareClick={onSquareClick} disabled={false} />);

    await userEvent.click(screen.getByRole("button", { name: "Square 6, empty" }));

    expect(onSquareClick).toHaveBeenCalledTimes(1);
    expect(onSquareClick).toHaveBeenCalledWith(5);
  });

  it("still reports clicks on a marked square, so the server can reject them", async () => {
    const onSquareClick = vi.fn();
    render(<Board cells={markedCells} onSquareClick={onSquareClick} disabled={false} />);

    await userEvent.click(screen.getByRole("button", { name: "Square 1, X" }));

    expect(onSquareClick).toHaveBeenCalledWith(0);
  });

  it("ignores clicks while disabled", async () => {
    const onSquareClick = vi.fn();
    render(<Board cells={emptyCells} onSquareClick={onSquareClick} disabled />);

    await userEvent.click(screen.getByRole("button", { name: "Square 1, empty" }));

    expect(onSquareClick).not.toHaveBeenCalled();
  });
});
