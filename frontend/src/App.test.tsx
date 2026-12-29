import { act, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { authApi } from "./api/authApi";
import { localGameApi } from "./api/localGameApi";
import { makeLocalGame } from "./test/fixtures";
import { loadApp } from "./test/loadApp";
import { User } from "./types/authTypes";

const user = { id: "1", username: "Brian" };

describe("refreshing the page", () => {
  beforeEach(() => {
    vi.spyOn(localGameApi, "newGame").mockResolvedValue(makeLocalGame());
  });

  // Each URL waits for `me` in a different place: RequireAuth for /lobby, LoginPage for /login.
  it.each([
    { url: "/lobby", expectedPage: "Lobby" },
    { url: "/login", expectedPage: "Local game" },
  ])("never shows the login page at $url when the session is valid", async ({ url, expectedPage }) => {
    let answerMe!: (user: User) => void;
    vi.spyOn(authApi, "me").mockReturnValue(
      new Promise<User>((resolve) => {
        answerMe = resolve;
      }),
    );

    loadApp(url);

    // `me` has not answered yet, which is when a flash would happen.
    expect(screen.getByText("Loading...")).toBeInTheDocument();
    expect(screen.queryByLabelText("Password")).not.toBeInTheDocument();

    await act(async () => answerMe(user));

    expect(screen.getByRole("heading", { name: expectedPage })).toBeInTheDocument();
    expect(screen.queryByLabelText("Password")).not.toBeInTheDocument();
  });
});
