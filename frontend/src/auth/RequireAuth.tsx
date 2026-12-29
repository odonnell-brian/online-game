import { Navigate, Outlet, useLocation } from "react-router";
import { useAuth } from "./useAuth";

/**
 * Wraps the routes that need a login. `<Outlet />` is where React Router draws the wrapped page.
 *
 * This is for convenience only. The server's 401 is the protection.
 */
export function RequireAuth() {
  const auth = useAuth();
  const location = useLocation();

  switch (auth.authState.status) {
    case "LOGGED_IN":
      return <Outlet />;
    case "LOGGED_OUT":
      return <Navigate to="/login" state={{ from: location }} replace />;
    case "LOADING":
      return <p>Loading...</p>;
    case "ERROR":
      return (
        <p className="error" role="alert">
          {auth.authState.error}
        </p>
      );
  }
}
