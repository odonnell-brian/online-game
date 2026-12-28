import {
  createContext,
  ReactNode,
  useContext,
  useEffect,
  useState,
} from "react";
import { authApi } from "../api/authApi";
import { ApiError } from "../api/http";
import { Credentials, User } from "../types/authTypes";
import { errorMessage } from "../util/errorUtils";

/** What the app knows about who is logged in. `ERROR` means the check failed, so it could be either. */
export type AuthState =
  | { status: "LOGGED_IN"; user: User }
  | { status: "LOGGED_OUT" }
  | { status: "LOADING" }
  | { status: "ERROR"; error: string };

export interface AuthContextValue {
  authState: AuthState;
  login: (credentials: Credentials) => Promise<void>;
  register: (credentials: Credentials) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

/**
 * Shares who is logged in with every component inside it.
 *
 * Asks the server once, when it first loads. If `login`, `register` or `logout` fails, the state stays as it was and the
 * caller gets the error.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [authState, setAuthState] = useState<AuthState>({
    status: "LOADING",
  });

  useEffect(() => {
    authApi
      .me()
      .then((u) => setAuthState({ status: "LOGGED_IN", user: u }))
      .catch((err) => {
        if (err instanceof ApiError && err.status === 401) {
          setAuthState({ status: "LOGGED_OUT" });
        } else {
          setAuthState({ status: "ERROR", error: errorMessage(err) });
        }
      });
  }, []);

  const login = async (credentials: Credentials) => {
    const user = await authApi.login(credentials);
    setAuthState({ status: "LOGGED_IN", user });
  };

  const logout = async () => {
    await authApi.logout();
    setAuthState({ status: "LOGGED_OUT" });
  };

  const register = async (credentials: Credentials) => {
    await authApi.register(credentials);
  };

  return (
    <AuthContext value={{ authState, login, logout, register }}>
      {children}
    </AuthContext>
  );
}

/** Who is logged in. Only works inside an `AuthProvider`. */
export function useAuth() {
  const auth = useContext(AuthContext);
  if (auth === null) {
    throw new Error("useAuth must be used inside an AuthProvider");
  }
  return auth;
}
