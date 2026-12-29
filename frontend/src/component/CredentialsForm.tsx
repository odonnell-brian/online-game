import { FormEvent, useState } from "react";
import { Credentials } from "../types/authTypes";

interface CredentialsFormProps {
  submitLabel: string;
  /** Tells password managers whether to fill in a saved password or offer to create one. */
  passwordAutoComplete: "current-password" | "new-password";
  onSubmit: (credentials: Credentials) => void;
  /** True while a request is in flight. */
  pending: boolean;
  error: string | null;
}

/** The username and password fields. The page using it sends the request. */
export function CredentialsForm({
  submitLabel,
  passwordAutoComplete,
  onSubmit,
  pending,
  error,
}: CredentialsFormProps) {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");

  const handleSubmit = (event: FormEvent) => {
    // Without this, the browser submits the form itself and reloads the page.
    event.preventDefault();
    onSubmit({ username, password });
  };

  return (
    <form className="credentials" onSubmit={handleSubmit}>
      <label>
        Username
        <input
          name="username"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          required
          value={username}
          onChange={(event) => setUsername(event.target.value)}
        />
      </label>
      <label>
        Password
        <input
          name="password"
          type="password"
          autoComplete={passwordAutoComplete}
          required
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
      </label>
      {error && (
        <p className="error" role="alert">
          {error}
        </p>
      )}
      <button type="submit" disabled={pending}>
        {submitLabel}
      </button>
    </form>
  );
}
