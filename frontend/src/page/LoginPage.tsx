import { useState } from "react";
import { CredentialsForm } from "../component/CredentialsForm";
import { Credentials } from "../types/authTypes";
import { useAuth } from "../auth/useAuth";
import { errorMessage } from "../util/errorUtils";
import { createPath, Link, Location, Navigate, useLocation } from "react-router";

/** Logs in, then returns to the page that `RequireAuth` redirected from, or to the local game if there was none. */
export function LoginPage() {
  const [pending, setPending] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);

  const auth = useAuth();
  const { state } = useLocation();
  const fromLocation = state?.from as Location | undefined;

  const login = (credentials: Credentials) => {
    setPending(true);
    setError(null);
    auth
      .login(credentials)
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setPending(false));
  };

  if (auth.authState.status === "LOGGED_IN") {
    const redirectPath = fromLocation ? createPath(fromLocation) : "/";
    return <Navigate to={redirectPath} replace />;
  } else if (auth.authState.status === "LOADING") {
    return <p>Loading...</p>;
  }

  return (
    <section>
      <h2>Log in</h2>
      {state?.registered && <p role="status">Account created. You can log in now.</p>}
      <CredentialsForm
        submitLabel="Log in"
        passwordAutoComplete="current-password"
        onSubmit={login}
        pending={pending}
        error={error}
      />
      <p>
        No account yet?{" "}
        <Link to="/register" state={state}>
          Register
        </Link>
      </p>
    </section>
  );
}
