import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { authApi } from "../api/authApi";
import { loadApp } from "../test/loadApp";

describe("Header", () => {
  it("shows the username, and logs out", async () => {
    vi.spyOn(authApi, "me").mockResolvedValue({ id: "1", username: "Brian" });
    vi.spyOn(authApi, "logout").mockResolvedValue(undefined);
    loadApp("/lobby");
    expect(await screen.findByText("Brian")).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Log out" }));

    expect(await screen.findByLabelText("Password")).toBeInTheDocument();
    expect(screen.queryByText("Brian")).not.toBeInTheDocument();
  });

  it("says why a logout failed, and still shows the user", async () => {
    vi.spyOn(authApi, "me").mockResolvedValue({ id: "1", username: "Brian" });
    vi.spyOn(authApi, "logout").mockRejectedValue(new TypeError("Failed to fetch"));
    loadApp("/lobby");

    await userEvent.click(await screen.findByRole("button", { name: "Log out" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Failed to fetch");
    expect(screen.getByText("Brian")).toBeInTheDocument();
  });
});
