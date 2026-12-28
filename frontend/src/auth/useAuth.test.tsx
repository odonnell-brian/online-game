import { act, render, renderHook, waitFor } from "@testing-library/react";
import { useEffect } from "react";
import { describe, expect, it, vi } from "vitest";
import { authApi } from "../api/authApi";
import { ApiError } from "../api/http";
import { AuthProvider, useAuth } from "./useAuth";

const user = { id: "1", username: "Brian" };
const credentials = { username: "Brian", password: "correct horse" };

/** Renders a component that uses `useAuth`, and returns every status it saw, in order. */
function recordStatuses(): string[] {
  const statuses: string[] = [];

  function Probe() {
    const { status } = useAuth().authState;
    useEffect(() => {
      statuses.push(status);
    }, [status]);
    return null;
  }

  render(
    <AuthProvider>
      <Probe />
    </AuthProvider>,
  );
  return statuses;
}

describe("AuthProvider on first load", () => {
  it("goes straight from loading to logged in when the session is valid", async () => {
    vi.spyOn(authApi, "me").mockResolvedValue(user);

    const statuses = recordStatuses();

    await waitFor(() => expect(statuses).toEqual(["LOADING", "LOGGED_IN"]));
  });

  it("is logged out after a 401", async () => {
    vi.spyOn(authApi, "me").mockRejectedValue(new ApiError(401, "Login required."));

    const statuses = recordStatuses();

    await waitFor(() => expect(statuses).toEqual(["LOADING", "LOGGED_OUT"]));
  });

  it.each([
    { name: "the server fails", error: new ApiError(500, "An unexpected error occurred.") },
    { name: "the network fails", error: new TypeError("Failed to fetch") },
  ])("reports an error, not a logout, when $name", async ({ error }) => {
    vi.spyOn(authApi, "me").mockRejectedValue(error);

    const statuses = recordStatuses();

    await waitFor(() => expect(statuses).toEqual(["LOADING", "ERROR"]));
  });
});

describe("useAuth actions", () => {
  async function renderLoggedOut() {
    vi.spyOn(authApi, "me").mockRejectedValue(new ApiError(401, "Login required."));
    const { result } = renderHook(() => useAuth(), { wrapper: AuthProvider });
    await waitFor(() => expect(result.current.authState.status).toBe("LOGGED_OUT"));
    return result;
  }

  async function renderLoggedIn() {
    vi.spyOn(authApi, "me").mockResolvedValue(user);
    const { result } = renderHook(() => useAuth(), { wrapper: AuthProvider });
    await waitFor(() => expect(result.current.authState.status).toBe("LOGGED_IN"));
    return result;
  }

  it("login stores the user the server returned", async () => {
    vi.spyOn(authApi, "login").mockResolvedValue(user);
    const result = await renderLoggedOut();

    await act(async () => result.current.login(credentials));

    expect(authApi.login).toHaveBeenCalledWith(credentials);
    expect(result.current.authState).toEqual({ status: "LOGGED_IN", user });
  });

  it("a failed login reaches the caller and stays logged out", async () => {
    const error = new ApiError(401, "Invalid username or password.");
    vi.spyOn(authApi, "login").mockRejectedValue(error);
    const result = await renderLoggedOut();

    await act(async () => {
      await expect(result.current.login(credentials)).rejects.toBe(error);
    });

    expect(result.current.authState).toEqual({ status: "LOGGED_OUT" });
  });

  it("register creates the account without logging in", async () => {
    vi.spyOn(authApi, "register").mockResolvedValue(user);
    const result = await renderLoggedOut();

    await act(async () => result.current.register(credentials));

    expect(authApi.register).toHaveBeenCalledWith(credentials);
    expect(result.current.authState).toEqual({ status: "LOGGED_OUT" });
  });

  it("logout forgets the user", async () => {
    vi.spyOn(authApi, "logout").mockResolvedValue(undefined);
    const result = await renderLoggedIn();

    await act(async () => result.current.logout());

    expect(result.current.authState).toEqual({ status: "LOGGED_OUT" });
  });

  it("a failed logout reaches the caller and stays logged in", async () => {
    const error = new TypeError("Failed to fetch");
    vi.spyOn(authApi, "logout").mockRejectedValue(error);
    const result = await renderLoggedIn();

    await act(async () => {
      await expect(result.current.logout()).rejects.toBe(error);
    });

    expect(result.current.authState).toEqual({ status: "LOGGED_IN", user });
  });
});
