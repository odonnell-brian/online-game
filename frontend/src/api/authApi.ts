import { Credentials, User } from "../types/authTypes";
import { request } from "./http";

const BASE_URL = "/api/auth";

/** Creates the account only. The server does not log the new user in. */
const register = (credentials: Credentials) =>
  request<User>(`${BASE_URL}/register`, {
    method: "POST",
    body: JSON.stringify(credentials),
  });

const login = (credentials: Credentials) =>
  request<User>(`${BASE_URL}/login`, {
    method: "POST",
    body: JSON.stringify(credentials),
  });

const logout = () => request<void>(`${BASE_URL}/logout`, { method: "POST" });

/** The current user. Throws an `ApiError` with status 401 when nobody is logged in. */
const me = () => request<User>(`${BASE_URL}/me`);

export const authApi = {
  register,
  login,
  logout,
  me,
};
