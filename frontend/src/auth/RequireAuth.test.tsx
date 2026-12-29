import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router";
import { describe, expect, it, vi } from "vitest";
import { authApi } from "../api/authApi";
import { ApiError } from "../api/http";
import { RequireAuth } from "./RequireAuth";
import { AuthProvider } from "./useAuth";

/** Uses a stand-in login page, because the real one hides a redirect that came too early. */
function renderGuardedPage() {
  render(
    <MemoryRouter initialEntries={["/secret"]}>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<p>Login page</p>} />
          <Route element={<RequireAuth />}>
            <Route path="/secret" element={<p>Secret page</p>} />
          </Route>
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  );
}

describe("RequireAuth", () => {
  it("shows the page to a logged-in user", async () => {
    vi.spyOn(authApi, "me").mockResolvedValue({ id: "1", username: "Brian" });
    renderGuardedPage();

    expect(await screen.findByText("Secret page")).toBeInTheDocument();
  });

  it("redirects to login when logged out", async () => {
    vi.spyOn(authApi, "me").mockRejectedValue(new ApiError(401, "Login required."));
    renderGuardedPage();

    expect(await screen.findByText("Login page")).toBeInTheDocument();
    expect(screen.queryByText("Secret page")).not.toBeInTheDocument();
  });

  it("waits, without redirecting, until the server answers", () => {
    vi.spyOn(authApi, "me").mockReturnValue(new Promise(() => {}));
    renderGuardedPage();

    expect(screen.getByText("Loading...")).toBeInTheDocument();
    expect(screen.queryByText("Login page")).not.toBeInTheDocument();
  });

  it("shows the error, without redirecting, when the check fails", async () => {
    vi.spyOn(authApi, "me").mockRejectedValue(new TypeError("Failed to fetch"));
    renderGuardedPage();

    expect(await screen.findByRole("alert")).toHaveTextContent("Failed to fetch");
    expect(screen.queryByText("Login page")).not.toBeInTheDocument();
    expect(screen.queryByText("Secret page")).not.toBeInTheDocument();
  });
});
