import { Link } from "react-router";
import { useAuth } from "../auth/useAuth";
import { LogoutButton } from "./LogoutButton";

/** The title, the main links and who is logged in. */
export function Header() {
  return (
    <header className="site-header">
      <h1>Brian's Application</h1>
      <nav aria-label="Main">
        <Link to="/">Local game</Link>
        <Link to="/lobby">Lobby</Link>
      </nav>
      <div className="account">
        <AccountStatus />
      </div>
    </header>
  );
}

function AccountStatus() {
  const { authState } = useAuth();

  switch (authState.status) {
    case "LOADING":
      return null;
    case "LOGGED_IN":
      return (
        <>
          <span>{authState.user.username}</span>
          <LogoutButton />
        </>
      );
    case "LOGGED_OUT":
      return (
        <>
          <Link to="/login">Log in</Link>
          <Link to="/register">Register</Link>
        </>
      );
    case "ERROR":
      return <span className="error">Login status unavailable</span>;
  }
}
