import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { authApi } from "../api/authApi";
import { ApiError } from "../api/http";
import { localGameApi } from "../api/localGameApi";
import { makeLocalGame } from "../test/fixtures";
import { loadApp } from "../test/loadApp";

const user = { id: "1", username: "Brian" };
const credentials = { username: "Brian", password: "correct horse" };

async function submitForm(buttonName: string) {
  await userEvent.type(await screen.findByLabelText("Username"), credentials.username);
  await userEvent.type(screen.getByLabelText("Password"), credentials.password);
  await userEvent.click(screen.getByRole("button", { name: buttonName }));
}

/** The page itself, without the header, which has links with the same names. */
const page = () => within(screen.getByRole("main"));

beforeEach(() => {
  vi.spyOn(localGameApi, "newGame").mockResolvedValue(makeLocalGame());
  vi.spyOn(authApi, "me").mockRejectedValue(new ApiError(401, "Login required."));
});

describe("logging in", () => {
  it("returns to the protected page the user asked for", async () => {
    vi.spyOn(authApi, "login").mockResolvedValue(user);
    loadApp("/lobby");

    await submitForm("Log in");

    expect(await screen.findByRole("heading", { name: "Lobby" })).toBeInTheDocument();
    expect(authApi.login).toHaveBeenCalledWith(credentials);
  });

  it("goes to the local game when the login page was opened directly", async () => {
    vi.spyOn(authApi, "login").mockResolvedValue(user);
    loadApp("/login");

    await submitForm("Log in");

    expect(await screen.findByRole("heading", { name: "Local game" })).toBeInTheDocument();
  });

  it("shows the server's error and allows another try", async () => {
    vi.spyOn(authApi, "login")
      .mockRejectedValueOnce(new ApiError(401, "Invalid username or password."))
      .mockResolvedValue(user);
    loadApp("/login");

    await submitForm("Log in");
    expect(await screen.findByRole("alert")).toHaveTextContent("Invalid username or password.");

    await userEvent.click(screen.getByRole("button", { name: "Log in" }));
    expect(await screen.findByRole("heading", { name: "Local game" })).toBeInTheDocument();
  });
});

describe("registering", () => {
  it("leads to login, then to the protected page the user first asked for", async () => {
    vi.spyOn(authApi, "register").mockResolvedValue(user);
    vi.spyOn(authApi, "login").mockResolvedValue(user);
    loadApp("/lobby");
    await screen.findByLabelText("Password");
    await userEvent.click(page().getByRole("link", { name: "Register" }));

    await submitForm("Register");

    expect(await screen.findByText(/Account created/)).toBeInTheDocument();
    expect(authApi.register).toHaveBeenCalledWith(credentials);

    await submitForm("Log in");

    expect(await screen.findByRole("heading", { name: "Lobby" })).toBeInTheDocument();
  });

  it("shows the server's error and stays on the page", async () => {
    vi.spyOn(authApi, "register").mockRejectedValue(new ApiError(409, "That username is taken."));
    loadApp("/register");

    await submitForm("Register");

    expect(await screen.findByRole("alert")).toHaveTextContent("That username is taken.");
    expect(screen.getByRole("button", { name: "Register" })).toBeEnabled();
  });
});

it("tells password managers which kind of password each form wants", async () => {
  loadApp("/login");
  expect(await screen.findByLabelText("Username")).toHaveAttribute("autocomplete", "username");
  expect(screen.getByLabelText("Password")).toHaveAttribute("autocomplete", "current-password");

  await userEvent.click(page().getByRole("link", { name: "Register" }));
  expect(screen.getByLabelText("Password")).toHaveAttribute("autocomplete", "new-password");
});
