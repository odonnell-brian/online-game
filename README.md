# Online Game

A two-player online board game: a Spring Boot 4 API, a React + TypeScript frontend, and an H2 database.

The game is the vehicle, not the goal. This project exists to get hands-on experience with:

1. **WebSockets**: real-time, bidirectional game state between server and clients
2. **Auth between client and server**: registration, login, sessions, and authorizing both HTTP and WebSocket traffic
3. **Common web security issues**: SQL injection, XSS, and CSRF, plus related issues (cross-site WebSocket hijacking, IDOR, cheating clients)

For each security topic the plan is to **see the attack work, then fix it, then write a test that proves the fix holds.**

---

## Project plan

### Which game

**Start with tic-tac-toe, design for chess.**

Tic-tac-toe keeps game rules to about 30 lines, so the time goes into WebSockets, auth, and security. To keep the door open for chess, game logic sits behind an interface from day one:

```java
public interface GameRules<S, M> {
    int minPlayers();
    int maxPlayers();
    S initialState();
    MoveResult<S> apply(S state, M move, Seat seat); // Ok(newState) or Rejected(reason)
    GameOutcome outcome(S state);                    // InProgress, Win(seat, reason), Draw(reason)
}
```

The shared types stay game-agnostic:

- `Seat(int index)` (0, 1, ...) instead of X/O or white/black. The label is a display concern for each game. An index rather than a two-value enum keeps the platform from being capped at two players.
- `GameOutcome` is a sealed type (`InProgress`, `Win(Seat winner, OutcomeReason reason)`, `Draw(OutcomeReason reason)`) rather than an enum like `WIN_X`. Sealing keeps the *kinds* of outcome fixed, so the compiler checks every `switch` over an outcome for completeness.
- Reasons are game-specific, so they are interfaces with a `code()`, implemented by each game's own enums. The core never needs to know every game's reasons, and the platform only stores and sends `code()`.
  - `OutcomeReason`: `TicTacToeOutcome` (`THREE_IN_A_ROW`, `BOARD_FULL`), later chess (`CHECKMATE`, `STALEMATE`, `REPETITION`)
  - `RejectionReason`: `CommonRejection` (`NOT_YOUR_TURN`, `GAME_OVER`, `INVALID_SEAT`) is shared, and each game adds its own (`TicTacToeRejection`: `SQUARE_OCCUPIED`, `OUT_OF_BOUNDS`)
  - Not sealed on purpose: sealing would make the core list, and so depend on, every game's enum. Enum constants rather than strings mean a typo in a reason doesn't compile.
- `GameRules.outcome` reports only endings the board decides. Resignation, timeouts, and forfeits are platform events that `GameService` handles.
- **N-player scope:** the *data model* supports any number of players now (seat indexes, a `GamePlayer` join table, `minPlayers`/`maxPlayers`), because changing a schema later is expensive. *Behaviour* that only N-player or hidden-information games need (non-rotating turn order, rankings or teams, per-player views of state) is deferred until a game needs it (see Phase 9). Tic-tac-toe and chess wouldn't exercise it, so it would be untested abstraction.

Swapping in chess later means writing `ChessRules` (or wrapping a library such as `chesslib`) and a new board component. The networking, auth, matchmaking, and persistence code stays the same.

### Target architecture

```
 Browser (React)                                Spring Boot
 ───────────────                                ───────────
 Login / Register ── HTTPS (REST + cookie) ──▶ Spring Security (session, CSRF)
 Lobby            ── REST ───────────────────▶ GameController (create / join / list)
 Game board       ◀═ WebSocket (STOMP) ══════▶ GameMessageController
                                                  │
                                                  ▼
                                               GameService ── GameRules (tic-tac-toe, later chess)
                                                  │
                                                  ▼
                                               JPA ── H2 (users, games, moves)
```

Key decisions:

| Decision | Choice | Why |
|---|---|---|
| Auth mechanism | **Server-side session + `HttpOnly` cookie** (Spring Security) | Browser-based app, so cookies are the natural fit. Cookies are also what make CSRF a real threat, which is the point of the exercise. A JWT stage can be added later for comparison (see Phase 9). |
| Password storage | `BCryptPasswordEncoder` (or Argon2) | Never store or log plaintext passwords. |
| WebSocket protocol | **STOMP over WebSocket** (`spring-boot-starter-websocket`, `@stomp/stompjs` on the client) | Gives topics/subscriptions and integrates with Spring Security's message-level authorization. Optionally build a raw `TextWebSocketHandler` spike first to see what STOMP abstracts away. |
| Source of truth | **Server-authoritative** | Clients send *intents* ("place X at 4"); the server validates turn, legality, and membership, then broadcasts the new state. The client never decides who won. |
| Persistence | JPA entities `User`, `Game`, `GamePlayer`, `Move` | `Game` holds the current board, so a game can be reloaded after refresh or reconnect. `Move` keeps the history of how it got there. |
| Schema changes | **Flyway from Phase 2**, with `ddl-auto=validate` | Starts before the first tables worth keeping, so every change is versioned and existing data is preserved. Adding it later would mean writing a baseline for a schema Hibernate generated. |
| Identifiers | **Random UUIDs** for users and games | IDs spread to every table, URL and client, so they are expensive to change later. UUIDs also cannot be guessed by counting. They do not replace authorization checks. |
| Scaling | **Single node, scale-ready habits** | Not planning to scale out, but nothing should block it. See [Scaling notes](#scaling-notes). |

### Scaling notes

This project runs on one server. These habits keep a second server possible without building infrastructure that isn't needed yet.

| Piece | Single-node default (what we use) | Swap to scale out | Habit to keep now |
|---|---|---|---|
| Game rules | Pure `GameRules` functions | Nothing to change | Keep rules stateless and free of framework code |
| HTTP sessions | In-memory (Tomcat) | Spring Session + Redis (config change) | Only touch sessions through `HttpSession` / Spring Security, never a custom static store |
| STOMP broker | `enableSimpleBroker` (in-memory) | `enableStompBrokerRelay` to RabbitMQ or ActiveMQ | Send through `SimpMessagingTemplate` and `/topic/...` / `/user/...` destinations; never hold references to other users' sessions |
| Live game state | Database | Database, optionally with a shared cache | The database is the source of truth. Any in-memory `Map<gameId, ...>` is only a cache. |
| Database | H2 | Postgres | Avoid H2-specific SQL |
| Concurrent moves | `@Version` optimistic locking on `Game` | Same | Needed even on one node: two tabs or a double-click can race, which could let a player move twice |

### Phases

Each phase should end with working code, tests, and a short note in this README about what was learned.

Spring Security, Spring's WebSocket support, React, and Hibernate handle much of the security in this plan without showing you. [security-internals.md](docs/security-internals.md) lists what each one does behind the scenes, how to make it visible, and exercises for building small versions yourself. Read the matching section before starting each security phase.

#### Phase 0: Clean up the template
- [x] Upgrade to current releases: Java 25 (LTS), Spring Boot 4.2 (Spring Framework 7, Spring Security 7, Hibernate 7, Jackson 3), Node 26 (LTS), React 19, Vite 8, Vitest 5, TypeScript 7
- [x] Remove the `Idea` template feature completely (entity, repository, service, controller, frontend components, tests, and its sections in the docs). It stays as a reference until the Phase 1 board works, and goes before Phase 2 starts.
- [x] Rename the project from its template name: package `com.brian.onlinegame`, main class `OnlineGameApplication`, Maven artifact and npm packages `online-game`
- [x] Turn off verbose error output that leaks internals. The old `server.error.include-*` settings are gone: Spring Boot 4 replaced them with `spring.web.error.*`, which are off by default.
- [x] Turn off the H2 console (it is an unauthenticated SQL shell)

#### Phase 1: Local game, no networking

Detailed steps and progress: [phase-1.md](docs/phase-1.md).

- [x] `GameRules` interface + `TicTacToeRules` with full unit tests (wins, draws, illegal moves, moving out of turn)
- [x] Thin, stateless REST endpoint (`POST /api/local/move` with `{cells, toMove, square}`) that calls `TicTacToeRules` and returns the new state, or a 422 with the reason the move was rejected. No persistence or auth yet.
- [x] React board component that plays a local hot-seat game through that endpoint. The board only renders state and sends move intents; it has no rules logic of its own (no TypeScript copy of the rules).
- **Learning goal:** a clean, framework-free game core that the rest of the system calls into. Rules exist only in Java from day one, and the "intent in, new state out" shape carries over to Phase 5, where STOMP replaces REST and the board component stays the same.

#### Phase 2: Users and authentication

Detailed steps and progress: [phase-2.md](docs/phase-2.md).

- [ ] **Add Flyway before creating any tables.** Put migrations in `src/main/resources/db/migration/`, starting with `V1__create_users.sql`, and change `ddl-auto=update` to `validate` so Hibernate checks the schema but never changes it. Use standard SQL, because Phase 8 moves to Postgres. Delete the local `data/` folder first: Flyway refuses to start on a database that already has tables it did not create.
- [ ] Add `spring-boot-starter-security`
- [ ] `User` entity (UUID id, username as typed, lowercase username, password hash, created at) and `UserRepository`. Other tables reference the id, never the username.
- [ ] **Case-insensitive usernames:** put the unique constraint on the lowercase username, so `Brian` and `brian` cannot both register, and look users up by it at login. Show the original everywhere else. Lowercase with `Locale.ROOT`, in one place, so the result does not depend on the server's language settings.
- [ ] **Race on register:** two signups for the same name can both pass an "is it taken?" check. Let the unique constraint decide, and turn the violation into a 409. Test that `Brian` then `brian` gets a 409, and that logging in as `BRIAN` works.
- [ ] `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`
- [ ] Session cookie settings: `HttpOnly`, `SameSite=Lax`, `Secure` (when on HTTPS)
- [ ] For a JSON login endpoint (instead of Spring's built-in form login), save the `SecurityContext` to the session yourself. Since Spring Security 6 this is no longer automatic, and skipping it makes login appear to work while the next request comes back unauthenticated. See [security-internals.md](docs/security-internals.md#2-authentication-flow).
- [ ] Change the session ID on login (Spring's session fixation protection, verify it is on)
- [ ] Generic login error messages ("invalid username or password") so usernames cannot be enumerated
- [ ] Basic rate limiting or lockout on login attempts
- [ ] Frontend: login/register pages, an auth context (`useAuth`) driven by `/api/auth/me`, protected routes
- [ ] Update `frontend/src/api/http.ts` to send `credentials: 'include'` and handle 401 by redirecting to login
- **Learning goal:** how a session is created, carried by the browser, and checked on every request

#### Phase 3: CSRF
- [ ] **Set up a real attacker site.** Browsers decide "same-site" by scheme and registrable domain and **ignore the port**, so a page on `localhost:6000` is the *same site* as the app on `localhost:5173`. `SameSite` cookies do nothing against it, which can make it look as though `SameSite` never works. Serve the evil page from a different hostname instead:
  - quickest: open the app at `http://localhost:5173` and serve the evil page at `http://127.0.0.1:6000` (`localhost` and `127.0.0.1` are different sites)
  - more realistic: add `127.0.0.1 evil.test` to your hosts file (`C:\Windows\System32\drivers\etc\hosts`) and serve the page at `http://evil.test:6000`
- [ ] **See it break:** temporarily disable CSRF protection *and* set the session cookie to `SameSite=None` (this requires `Secure`, which Chrome allows on `http://localhost`). Have the evil page auto-submit a form to `POST /api/games` or `/api/auth/logout`, and confirm it succeeds using the victim's cookie.
- [ ] **See `SameSite` alone:** switch the cookie back to `SameSite=Lax` with CSRF still disabled, and confirm the cross-site form POST now arrives *without* the cookie. Then try the same attack from a same-site page (`localhost:6000`) and watch it succeed again. That is the scenario `SameSite` does not cover, for example a compromised sibling subdomain.
- [ ] **Fix it:** enable Spring Security CSRF for a single-page app (`csrf.spa()`, or `CookieCsrfTokenRepository.withHttpOnlyFalse()` plus a request handler, configured by hand). The frontend reads the `XSRF-TOKEN` cookie and sends it back as the `X-XSRF-TOKEN` header on every state-changing request (`http.ts` is the single place to add this).
- [ ] Write down why `SameSite=Lax` helps but does not replace tokens: it fails same-site attackers, and older or unusual browsers apply it differently
- [ ] Make sure no state changes happen on `GET`
- [ ] Tests: `MockMvc` requests without a CSRF token get 403; requests `.with(csrf())` succeed
- **Learning goal:** why cookie-based auth needs CSRF defenses, and how the synchronizer/double-submit token pattern works

#### Phase 4: Lobby and matchmaking (REST)
- [ ] `Game` entity: UUID id, game type (a stable code such as `TIC_TAC_TOE`, which selects the `GameRules` to use), status (`WAITING`, `IN_PROGRESS`, `FINISHED`), board state, seat to move, result (winning seat or draw, plus a reason that can come from the rules, such as three in a row, or from the platform, such as resignation or timeout), and a `@Version` column for optimistic locking
- [ ] `GamePlayer` join entity: game, user, seat index. Add unique constraints on (game, seat) and (game, user). Tic-tac-toe only ever has two rows, but a join table means N-player games are a code change, not a schema migration.
- [ ] `Move` entity: game, move number (starting at 1), seat, the move itself, created at. Add a unique constraint on (game, move number). The seat leads to the user through `GamePlayer`. Store the move in a format each game defines, so chess does not need new columns. The table is created here and first written to in Phase 5.
- [ ] A game starts once it has `minPlayers()` players and accepts no more than `maxPlayers()` (both 2 for tic-tac-toe)
- [ ] **Race on join:** two users joining the same `WAITING` game at once must not take the same seat or exceed `maxPlayers()`. The (game, seat) unique constraint is the database-level backstop. Test it with concurrent requests and confirm one gets a conflict (409).
- [ ] `POST /api/games` (create), `GET /api/games?status=WAITING` (list open games), `POST /api/games/{id}/join`, `GET /api/games/{id}`
- [ ] **Authorization (IDOR):** a user can only act on games they belong to. Test that user C gets 403 on a game between A and B.
- [ ] Frontend lobby page: list open games, create, join
- **Learning goal:** authentication (who are you) vs. authorization (what are you allowed to touch)

#### Phase 5: Real-time play over WebSockets
- [ ] Add `spring-boot-starter-websocket`; configure a STOMP endpoint at `/ws` with a simple broker
- [ ] Destinations:
  - Client sends moves to `/app/games/{id}/move`
  - Server broadcasts state to `/topic/games/{id}`
  - Server sends private errors to `/user/queue/errors`
- [ ] The WebSocket handshake reuses the HTTP session cookie, so the `Principal` is available in message handlers
- [ ] Message-level security (`@EnableWebSocketSecurity` / `AuthorizationManager<Message<?>>`): require auth for all messages, and check game membership on both `SEND` and `SUBSCRIBE`
- [ ] Server-side move validation: right player, right turn, legal square, game in progress. Never trust the client's board.
- [ ] Save each accepted move to `Move` in the same transaction that updates `Game`, so the history and the board cannot disagree. Broadcast only after the transaction commits.
- [ ] **Race on move:** two moves for the same game arriving together (two tabs, a double-click) must not both apply. Rely on the `@Version` column, catch `OptimisticLockingFailureException`, and send the loser an error on `/user/queue/errors`. Test it with two concurrent STOMP clients.
- [ ] Handle reconnects: on (re)subscribe, the client fetches current state via `GET /api/games/{id}`
- [ ] Handle disconnects: listen for `SessionDisconnectEvent`; decide on a forfeit timeout or just mark the player as away
- [ ] Vite: add `ws: true` to a `/ws` proxy entry in `frontend/vite.config.ts`
- [ ] Frontend: `useGameSocket(gameId)` hook wrapping `@stomp/stompjs`, with connection status shown in the UI
- [ ] Tests: integration test with a `WebSocketStompClient` playing a full game; a test that a non-member cannot subscribe or send moves
- **Learning goal:** WebSocket lifecycle (handshake, frames, heartbeats, disconnects), pub/sub, and why authorization must be enforced per message, not just at connect time

#### Phase 6: WebSocket-specific security
- [ ] **Cross-Site WebSocket Hijacking (CSWSH):** the same-origin policy does not apply to WebSockets, so any page can open a socket to your server, and the browser attaches cookies to the handshake. Build an evil page that opens a socket to `/ws` and reads game state. Two things decide whether it works:
  - **The Origin check:** Spring only allows same-origin handshakes by default, so to see the attack you first have to loosen it (for example `setAllowedOriginPatterns("*")`). Ports *do* count for origins, so `localhost:6000` is a different origin.
  - **`SameSite`:** a `Lax` session cookie is not sent on a cross-site handshake (`127.0.0.1` or `evil.test`) but *is* sent on a same-site one (`localhost:6000`). Try both.
  - **Fix it:** use `setAllowedOriginPatterns(...)` with only the real frontend origin, and add a test that a handshake from any other `Origin` header is rejected.
- [ ] Spring's STOMP CSRF: by default Spring Security requires a CSRF token in the STOMP `CONNECT` frame headers. Send it from the client rather than disabling the check.
- [ ] Limit message size and send rate (`WebSocketTransportRegistration`) so a client cannot flood the server
- **Learning goal:** WebSockets have their own security model, and HTTP protections do not automatically carry over

#### Phase 7: XSS (via in-game chat and usernames)
- [ ] Add a per-game chat over the same STOMP connection; usernames are also displayed everywhere. Both are user-controlled strings rendered to other users.
- [ ] **See it break:** render a chat message with `dangerouslySetInnerHTML` (on a throwaway branch) and send `<img src=x onerror=alert(document.cookie)>`. Note that the `HttpOnly` session cookie is *not* readable, which shows why that flag matters, but the attacker can still make requests as the victim.
- [ ] **Fix it:** render as plain text (React escapes by default); never use `dangerouslySetInnerHTML` on user input; validate usernames to a strict pattern (e.g. `^[a-zA-Z0-9_]{3,20}$`)
- [ ] Watch for other sinks: `href={userValue}` (`javascript:` URLs), `innerHTML` in non-React code, error messages echoed from the server
- [ ] Add security headers: a strict `Content-Security-Policy` (no inline scripts), `X-Content-Type-Options: nosniff`, `frame-ancestors 'none'` (clickjacking)
- [ ] Tests: a component test that renders a malicious chat message and asserts it appears as text with no element injected
- **Learning goal:** stored XSS, output encoding vs. input validation, and CSP as defense in depth

#### Phase 8: SQL injection
- [ ] **First, switch H2 to Postgres in Docker.** Add a `compose.yaml` with a `postgres` service, swap the `h2` dependency for `org.postgresql:postgresql`, and update `spring.datasource.*`. Check that the Flyway migrations run on Postgres, and add Flyway's Postgres module. Postgres behaves more like a real target, and the least-privilege step below only means something with real database roles. Spring Boot's Docker Compose support (`spring-boot-docker-compose`) can start the container for you on `mvn spring-boot:run`.
- [ ] Add a feature that needs a query with user input, such as player search (`GET /api/users?search=...`) or match history filtering and sorting
- [ ] **See it break:** on a throwaway branch, build the query with string concatenation through `JdbcTemplate` or `EntityManager.createNativeQuery("... WHERE username LIKE '%" + search + "%'")`. Exploit it with `' OR '1'='1` and a `UNION SELECT` that dumps password hashes.
- [ ] **Fix it:** parameterized queries (Spring Data derived queries, `@Query` with named parameters, or `?` placeholders in `JdbcTemplate`)
- [ ] The subtle case: **`ORDER BY` columns cannot be parameterized.** Map a user-supplied sort key to an allowlist of column names.
- [ ] Least privilege: create a Postgres role for the app that can `SELECT`/`INSERT`/`UPDATE`/`DELETE` but not `DROP` or `ALTER`, and keep schema changes under a separate admin role (Flyway runs as the admin role, the app as the restricted one). Re-run the injection payloads and see what the attacker can and cannot do now.
- [ ] Tests: a repository/controller test that passes injection payloads and asserts they are treated as literal strings
- **Learning goal:** why JPA protects you by default, and the specific places where it stops protecting you

#### Phase 9 (optional): Stretch goals
- [ ] **JWT comparison:** add a second auth mode with a short-lived access token in memory and a refresh token in an `HttpOnly` cookie. Compare the CSRF and XSS trade-offs against sessions.
- [ ] Swap tic-tac-toe for chess via the `GameRules` interface
- [ ] **A game with hidden information or more than two players** (a simple card game, for example). Design the deferred behaviour then: which seats may move, rankings, and a per-player view such as `V view(S state, Seat viewer)`. Security exercise: broadcasting full state on `/topic/games/{id}` leaks every player's hand to anyone reading the socket traffic. Show the leak, then fix it with per-user destinations (`/user/queue/...`).
- [ ] Spectator mode (read-only subscriptions) and a game clock
- [ ] Run [OWASP ZAP](https://www.zaproxy.org/) against the app and fix what it finds
- [ ] Deploy behind HTTPS (cookies with `Secure`, HSTS header)
- [ ] Scale-out thinking: what breaks with two server instances (in-memory broker, sessions) and how a relay broker or Spring Session + Redis fixes it

### Security checklist

A running checklist to confirm before calling the project done:

| Area | Check |
|---|---|
| Passwords | Hashed with BCrypt/Argon2; never logged; minimum length enforced |
| Session | `HttpOnly`, `SameSite`, `Secure` (on HTTPS); ID rotated on login; invalidated on logout |
| CSRF | Token required on all state-changing HTTP requests and on STOMP `CONNECT` |
| WebSocket | Origin allowlist; auth required for all frames; membership checked on `SEND` and `SUBSCRIBE`; size/rate limits |
| Authorization | Every game endpoint and message checks the current user is a participant |
| Game integrity | Server validates every move; client state is display only |
| XSS | No `dangerouslySetInnerHTML` on user data; strict username validation; CSP header set |
| SQLi | No string-built SQL; sort/filter columns allowlisted |
| Errors | No stack traces or internal messages in responses |
| Dev tools | H2 console disabled or restricted outside local dev |

### Learning log

Add a short entry here as each phase is completed: what was built, what surprised you, and links to the relevant commits.

---

## Development setup

- Backend: Java 25, Spring Boot 4.2, Spring Web MVC, Spring Data JPA (Hibernate 7), Bean Validation
- Frontend: React 19, TypeScript 7 (strict), Vite 8, Vitest 5
- Database: H2, stored in a local file (no database install needed)

More detailed guides are in [docs/](docs/):

- [backend.md](docs/backend.md): backend layout, entry points, and how each piece is wired to Spring
- [frontend.md](docs/frontend.md): frontend layout, entry points, and tooling
- [phase-1.md](docs/phase-1.md): detailed steps, progress and decisions for Phase 1
- [phase-2.md](docs/phase-2.md): detailed steps, progress and decisions for Phase 2
- [security-internals.md](docs/security-internals.md): what the frameworks do for security behind the scenes, and exercises for learning it

## Prerequisites

Install these first and confirm each version in a terminal.

| Tool | Version | Check | Notes |
|---|---|---|---|
| JDK | 25 (current LTS) | `java -version` | Any distribution (Temurin, Corretto, etc.) |
| Maven | 3.9+ | `mvn -version` | Needed on your PATH for `npm run dev`. Not needed if you run the backend from IntelliJ. |
| Node.js | 26 (current LTS; 22.22+ or 24.15+ also work) | `node -v` and `npm -v` | npm ships with Node |
| Git | any recent | `git --version` | |

`JAVA_HOME` should point at the JDK 25 install so Maven uses the right Java.

## Quick start (one command)

From the project root (the folder containing `pom.xml`):

```bash
npm run setup    # once: installs root and frontend dependencies
npm run dev      # starts the backend (8080) and frontend (5173) together
```

Then open **http://localhost:5173**.

Output from both processes appears in one terminal, labeled `api` and `web`. Stop both with Ctrl+C.

## Running the pieces separately

### Backend (port 8080)

Either use Maven:

```bash
mvn spring-boot:run
```

or open the project folder in IntelliJ (File > Open, choose the folder with `pom.xml`), let Maven finish importing, then run `OnlineGameApplication` with the green arrow next to `main`.

### Frontend (port 5173)

```bash
cd frontend
npm install
npm run dev
```

Vite proxies any request starting with `/api` to the backend at `http://127.0.0.1:8080`, so no CORS setup is needed. Always call the API with relative URLs (for example `/api/local/new`).

## Verify it works

1. Open http://localhost:5173.
2. Play a move. X should appear, and the status should change to "O to move".
3. Click the same square again. "Move rejected: SQUARE_OCCUPIED" should appear.
4. Click "Lobby". The login page should appear. Register, then log in, and you should land on the lobby with your username in the header.

You can also hit the API directly:

- `GET http://localhost:8080/api/local/new` returns an empty board as JSON
- `POST http://localhost:8080/api/local/move` applies a move (`Content-Type: application/json`, body `{"cells":[...],"toMove":0,"square":4}`, with the `cells` from the previous response)

## Database

H2 runs inside the backend process and stores data in `./data/onlinegame` (created on first run, ignored by git). Flyway creates the tables from the migrations in `src/main/resources/db/migration/`.

The H2 console is off, because it is a SQL shell with no login. To look at the data, connect a separate SQL client, such as IntelliJ's database tool, even while the backend is running:

- JDBC URL: `jdbc:h2:file:./data/onlinegame;AUTO_SERVER=TRUE`, with the full path to `data/onlinegame` if the client runs from another folder
- User: `sa`, password: blank

To reset the data, stop the backend and delete the `data/` folder.

To use an in-memory database instead (data resets on every restart), set this in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:mem:onlinegame;DB_CLOSE_DELAY=-1
```

### Switching to Postgres (optional)

1. In `pom.xml`, replace the `h2` dependency with `org.postgresql:postgresql`, and add `org.flywaydb:flyway-database-postgresql`.
2. Update the `spring.datasource.*` lines in `application.properties`.
3. Start a local database, for example: `docker run -e POSTGRES_PASSWORD=pw -p 5432:5432 postgres`.

## Project structure

```
.
├── pom.xml                      Maven build and backend dependencies
├── package.json                 Root scripts: setup and dev
├── src/main/
│   ├── java/com/brian/onlinegame/
│   │   ├── OnlineGameApplication.java       Backend entry point
│   │   ├── core/                              Game core: plain Java, no Spring
│   │   │   ├── GameRules.java                 The contract each game implements
│   │   │   ├── model/                         Types shared by every game (Seat, GameOutcome, ...)
│   │   │   └── tictactoe/                     Tic-tac-toe types and rules
│   │   ├── config/GameConfig.java             Registers the game rules as Spring beans
│   │   ├── controller/LocalGameController.java  Local game endpoints (/api/local)
│   │   ├── model/                             Request and response DTOs
│   │   └── exception/                         Maps exceptions to error responses
│   └── resources/application.properties
└── frontend/
    ├── index.html               Browser entry
    ├── vite.config.ts           Dev server and /api proxy
    ├── tsconfig.json
    └── src/
        ├── main.tsx             Mounts React, the router and AuthProvider
        ├── App.tsx              Header and routes
        ├── api/                 http.ts (fetch helper), authApi.ts and localGameApi.ts (backend calls)
        ├── auth/                useAuth (who is logged in), RequireAuth (guards pages)
        ├── page/                Login, register, lobby placeholder, not found
        ├── component/           Header, forms, and the local game
        ├── types/               Types mirroring the backend DTOs
        └── styles.css
```

When you change a DTO in `model/`, update the matching file in `frontend/src/types/`.

## Useful commands

| Command | Where | Purpose |
|---|---|---|
| `npm run setup` | root | Install root and frontend dependencies |
| `npm run dev` | root | Run backend and frontend together |
| `mvn spring-boot:run` | root | Run only the backend |
| `mvn test` | root | Run backend tests |
| `npm run dev` | `frontend/` | Run only the frontend |
| `npm test` | `frontend/` | Run frontend unit tests once (`npm run test:watch` to re-run on save) |
| `npm run build` | `frontend/` | Type-check and build to `frontend/dist/` |

## Troubleshooting

**Annotations or imports show red in IntelliJ.** Maven has not finished importing. Open the Maven tool window and click "Reload All Maven Projects", and make sure the project SDK is 25 (File > Project Structure).

**`mvn` is not recognized.** Install Maven and add its `bin` folder to your PATH, or run the backend from IntelliJ and start the frontend with `cd frontend && npm run dev`.

**Build fails with an "invalid target release" error.** Maven is using an older JDK. Check `java -version` and `JAVA_HOME`.

**Port 8080 or 5173 is already in use.** Stop the other process using that port. To change the backend port, set `server.port` in `application.properties` and update the proxy target in `frontend/vite.config.ts`.

**The page shows "Request failed (502)" and no board.** The backend is not running or is still starting. Wait until it is up, then click "New game".

**Occasional 2 second delay on the first request after a pause.** This is a local connection-setup delay between the browser and the dev server. Keeping the proxy target as `127.0.0.1` (not `localhost`) in `frontend/vite.config.ts` avoids IPv6 lookup delays on some machines.

**Backend fails at startup with an H2 database format error after pulling the upgrade.** H2 moved from 2.2 to 2.5, and newer H2 versions may not open database files written by older ones. Stop the backend and delete the `data/` folder (it only holds local dev data).

**Backend fails with "Found non-empty schema(s) "PUBLIC" but no schema history table".** The local database is from before Flyway was added. Stop the backend and delete `data/onlinegame.mv.db`, or move it if you want to keep it.

**`npm run setup` fails on an old Node version.** Upgrade to Node 26 (the current LTS). Vite 8, Vitest 5, and jsdom 31 require Node 22.22+ at minimum.