import { Route, Routes } from "react-router";
import { RequireAuth } from "./auth/RequireAuth";
import { Header } from "./component/Header";
import { LocalGame } from "./component/LocalGame";
import { LobbyPage } from "./page/LobbyPage";
import { LoginPage } from "./page/LoginPage";
import { NotFoundPage } from "./page/NotFoundPage";
import { RegisterPage } from "./page/RegisterPage";

/** The header and the routes. Needs a router and an `AuthProvider` around it. */
export default function App() {
  return (
    <>
      <Header />
      <main>
        <Routes>
          <Route path="/" element={<LocalGame />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route element={<RequireAuth />}>
            <Route path="/lobby" element={<LobbyPage />} />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
    </>
  );
}
