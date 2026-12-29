import { useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import { useAuth } from "../auth/useAuth";
import { CredentialsForm } from "../component/CredentialsForm";
import { Credentials } from "../types/authTypes";
import { errorMessage } from "../util/errorUtils";

/** Creates an account, then goes to the login page, because registering does not log the user in. */
export function RegisterPage() {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const auth = useAuth();
  const navigate = useNavigate();
  // Holds the page `RequireAuth` redirected from, if any. Passed along so that logging in still returns there.
  const { state } = useLocation();

  const register = (credentials: Credentials) => {
    setPending(true);
    setError(null);
    auth
      .register(credentials)
      .then(() => navigate("/login", { state: { ...state, registered: true }, replace: true }))
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setPending(false));
  };

  if (auth.authState.status === "LOGGED_IN") {
    return <Navigate to="/" replace />;
  } else if (auth.authState.status === "LOADING") {
    return <p>Loading...</p>;
  }

  return (
    <section>
      <h2>Register</h2>
      <p>Usernames are 3 to 20 letters, digits or underscores. Passwords need at least 8 characters.</p>
      <CredentialsForm
        submitLabel="Register"
        passwordAutoComplete="new-password"
        onSubmit={register}
        pending={pending}
        error={error}
      />
      <p>
        Already have an account?{" "}
        <Link to="/login" state={state}>
          Log in
        </Link>
      </p>
    </section>
  );
}
