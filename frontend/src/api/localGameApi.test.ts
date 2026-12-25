import { describe, expect, it, vi } from "vitest";
import { localGameApi } from "./localGameApi";
import { jsonResponse, makeLocalGame } from "../test/fixtures";

function stubFetch(body: unknown, status = 200) {
  const fetchMock = vi.fn().mockResolvedValue(jsonResponse(body, status));
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

describe("localGameApi", () => {
  it("newGame GETs the initial state", async () => {
    const game = makeLocalGame();
    const fetchMock = stubFetch(game);

    await expect(localGameApi.newGame()).resolves.toEqual(game);
    expect(fetchMock).toHaveBeenCalledWith("/api/local/new", expect.anything());
  });

  it("move POSTs the current state and the square, and returns the new state", async () => {
    const before = makeLocalGame();
    const after = makeLocalGame({ toMove: 1 });
    const fetchMock = stubFetch(after);

    await expect(localGameApi.move(before, 4)).resolves.toEqual(after);

    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe("/api/local/move");
    expect(options.method).toBe("POST");
    expect(JSON.parse(options.body)).toEqual({
      cells: before.cells,
      toMove: 0,
      square: 4,
    });
  });

  it("move throws the server's message when the move is rejected", async () => {
    stubFetch(
      { status: 422, detail: "Move rejected: SQUARE_OCCUPIED", reason: "SQUARE_OCCUPIED" },
      422,
    );

    await expect(localGameApi.move(makeLocalGame(), 0)).rejects.toThrow(
      "Move rejected: SQUARE_OCCUPIED",
    );
  });
});
