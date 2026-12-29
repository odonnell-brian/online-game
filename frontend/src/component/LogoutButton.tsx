import { useState } from "react";
import { useAuth } from "../auth/useAuth";
import { errorMessage } from "../util/errorUtils";

/** Logs out. If that fails, the user is still logged in, so it says why. */
export function LogoutButton() {
  const { logout } = useAuth();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleClick = () => {
    setPending(true);
    setError(null);
    logout()
      .catch((err) => setError(errorMessage(err)))
      .finally(() => setPending(false));
  };

  return (
    <>
      {error && (
        <span className="error" role="alert">
          {error}
        </span>
      )}
      <button type="button" onClick={handleClick} disabled={pending}>
        Log out
      </button>
    </>
  );
}
