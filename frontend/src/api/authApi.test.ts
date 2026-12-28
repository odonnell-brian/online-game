import { describe, expect, it, vi } from "vitest";
import { jsonResponse } from "../test/fixtures";
import { authApi } from "./authApi";

const user = { id: "3f0c8f0e-6f0b-4a55-9d0c-0d6f3f1b2a11", username: "Brian" };
const credentials = { username: "Brian", password: "correct horse" };

function stubFetch(response: Response) {
  const fetchMock = vi.fn().mockResolvedValue(response);
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

describe("authApi", () => {
  it.each([
    { name: "register", call: authApi.register, status: 201 },
    { name: "login", call: authApi.login, status: 200 },
  ])("$name POSTs the credentials and returns the user", async ({ name, call, status }) => {
    const fetchMock = stubFetch(jsonResponse(user, status));

    await expect(call(credentials)).resolves.toEqual(user);

    const [url, options] = fetchMock.mock.calls[0];
    expect(url).toBe(`/api/auth/${name}`);
    expect(options.method).toBe("POST");
    expect(JSON.parse(options.body)).toEqual(credentials);
  });

  it("logout POSTs and accepts the empty response", async () => {
    const fetchMock = stubFetch(new Response(null, { status: 204 }));

    await expect(authApi.logout()).resolves.toBeUndefined();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/auth/logout",
      expect.objectContaining({ method: "POST" }),
    );
  });

  it("me GETs the current user", async () => {
    const fetchMock = stubFetch(jsonResponse(user));

    await expect(authApi.me()).resolves.toEqual(user);
    expect(fetchMock).toHaveBeenCalledWith("/api/auth/me", expect.anything());
  });

  it("me throws a 401 ApiError when nobody is logged in", async () => {
    stubFetch(jsonResponse({ status: 401, detail: "Login required." }, 401));

    await expect(authApi.me()).rejects.toMatchObject({ name: "ApiError", status: 401 });
  });
});
