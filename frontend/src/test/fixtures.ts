import { LocalGameState } from "../types/localGameTypes";

/** An empty board with seat 0 to move, like the one the server returns. */
export function makeLocalGame(overrides: Partial<LocalGameState> = {}): LocalGameState {
  return {
    cells: Array.from({ length: 9 }, () => ({ seat: null })),
    toMove: 0,
    outcome: { status: "IN_PROGRESS", winner: null, reason: null },
    ...overrides,
  };
}

/** Builds a minimal fetch Response for stubbing the global fetch. */
export function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
