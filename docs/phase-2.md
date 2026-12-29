# Phase 2 work breakdown: users and authentication

The detailed steps and decisions for Phase 2 of the [project plan](../README.md#project-plan). Unticked steps are planned, not built.

**Next up:** Part G, wrapping up the phase. The hand-written login exercise is on the local branch `spike/hand-written-login` (never merge it).

Steps run in order, and each part ends with something you can run or test. Read the matching section of [security-internals.md](security-internals.md) before Parts B, C and D.

**Learning goal:** how a session is created, carried by the browser, and checked on every request.

---

## Decisions

### Settled before Part A ✅
These are one-way doors: they are stored with every account, so changing them later means migrating data.

| Question | Decision | Why |
|---|---|---|
| Which usernames are allowed? | `^[a-zA-Z0-9_]{3,20}$`, checked at registration | The README only adds this in Phase 7, but by then there could be accounts that break it. ASCII also keeps lowercasing simple. |
| Who generates the user id? | The application, as a random UUID | Works the same on H2 and Postgres. |
| Password length? | At least 8 characters, at most 72 **bytes** | BCrypt cannot use anything after byte 72. Bytes and characters differ: an emoji is 4 bytes. |

### To settle when we get there
These are easy to change later.

| Question | Suggestion | Why |
|---|---|---|
| CSRF protection during Phase 2? | Turn it off explicitly, with a comment pointing at Phase 3 | Spring Security turns it on by default, so every `POST` would get a 403, including local moves. Phase 3 is where it is attacked and then fixed. Until then, only run the app locally. |
| H2 console? | Off since A1 | It is an unauthenticated SQL shell, and letting it through the filter chain means loosening several rules. The database file allows a second connection (`AUTO_SERVER=TRUE`), so a separate SQL client can read it while the app runs. |
| Does the local game need a login? | No | It stores nothing and belongs to nobody. |
| Where do JPA entities go? | A new `entity` package | `model` holds the JSON shapes. Mixing the two makes it easy to return an entity, password hash included, from an endpoint. |
| Frontend routing? | React Router | Phase 4 needs URLs for the lobby and each game anyway. |

---

## Who writes what

| Piece | Who | Why |
|---|---|---|
| `V1__create_users.sql`, `User` entity | Brian | First example of each, and the data model is a one-way door |
| `SecurityConfig` | Brian | The wiring is the lesson |
| Registration, including the duplicate-name race | Brian | Core decision, and it handles failure |
| Login, session handling, `UserDetailsService` | Brian | Authentication code |
| Login throttling | Brian | Security decision with real trade-offs |
| `useAuth` | Brian | State, timing and failure |
| `RequireAuth`, the login page's submit logic | Brian | Authentication code, and the first form that sends a request |
| One or two tests per part, marked below | Brian | The cases most likely to break |
| Flyway dependency and settings, repository, DTOs, error mappings, `http.ts` changes, other pages, routes, styling, other tests, docs | Claude | Routine, or a repeat of an existing pattern |

---

## Part A: Database

### A1. Clear out old settings ✅
- [x] Delete `server.error.include-message` and `server.error.include-binding-errors` from `application.properties`. Spring Boot 4 replaced them with `spring.web.error.*`, which default to `never`, so no replacement lines are needed. This closes the open Phase 0 step.
- [x] Turn off the H2 console

### A2. Flyway ✅
- [x] Add `spring-boot-starter-flyway`, and `spring-boot-starter-flyway-test` for tests
- [x] Change `spring.jpa.hibernate.ddl-auto` from `update` to `validate`, so Hibernate checks the schema but never changes it
- [x] Move the old local database out of the way. It still had the `Idea` table, and Flyway refuses to start on a database with tables it did not create. On another PC, delete or move `data/onlinegame.mv.db` once.

### A3. The `users` table and entity ✅
- [x] **Brian:** `src/main/resources/db/migration/V1__create_users.sql`
  - Columns: id (UUID), username as typed, lowercase username, password hash, created at
  - Unique constraint on the lowercase username. Give it a name, so C2 can tell it apart from other violations.
  - Standard SQL only, because Phase 8 moves to Postgres. `user` is a reserved word there, so the table is `users`.
- [x] **Brian:** `User` entity in the `entity` package
- [x] `UserRepository`, with a lookup by lowercase username
- [x] Lowercase in **one place**, with `Locale.ROOT` (`Usernames.normalize`). With a Turkish locale, `"BRIAN".toLowerCase()` gives a dotless `ı`, and the lookup fails.
- [x] Repository test: the migration runs, the entity matches it, and `Brian` then `brian` breaks the constraint

Never edit a migration that has run on a database you want to keep. Flyway stores a checksum and refuses to start if the file changes. Add `V2__...` instead.

**Done when:** the backend starts on an empty database, and Flyway's `flyway_schema_history` table lists V1.

---

## Part B: The filter chain

Read [section 1](security-internals.md#1-the-security-filter-chain) first. Its exercise, writing a small filter by hand, is done and the filter is deleted.

### B1. Add Spring Security
- [x] Add `spring-boot-starter-security`, and `spring-boot-starter-security-test` for tests
- [x] Start the app before configuring anything, and see what broke. Everything is locked, and a generated password is in the log.

### B2. `SecurityConfig`
- [x] **Brian:** a `SecurityFilterChain` bean
  - Public: `/api/local/**`, register and login. Everything else needs a login, so a new endpoint is locked unless someone opens it.
  - CSRF off for now, with the comment
  - An unauthenticated request gets **401, not 403**. The default is 403 when there is no form login, and the frontend needs to tell the two apart.
- [x] The 401 body is a `ProblemDetail`, like every other error. Requests rejected by the filter chain never reach `GlobalExceptionHandler`, so it has to be written there.
- [x] A `PasswordEncoder` bean, using the delegating encoder so the algorithm can change later
- [x] Update `LocalGameControllerTest`, which will start failing: `@WebMvcTest` applies security too
- [x] **Brian's test** (written by Claude at Brian's request): an unknown `/api` route without a session returns 401. It proves the default is locked.

**Done when:** the local game still works without a login, and any other `/api` path returns 401.

---

## Part C: Registration

Read [section 3](security-internals.md#3-password-storage) first.

### C1. Request and response
- [x] `RegisterRequest(username, password)` with validation. A record's generated `toString()` prints every field, so override it to leave out the password, or it can end up in a log.
- [x] `UserResponse(id, username)`. Never return the entity.

### C2. `POST /api/auth/register`
- [x] **Brian:** the service method: validate, hash, save, and handle a taken name
  - **The race:** two signups for the same name can both pass an "is it taken?" check. Only the unique constraint can decide.
  - Think about *when* the database reports the violation. Saving an entity does not always send the SQL immediately, so it can surface later than the code that expects it.
  - A failed insert spoils the transaction it ran in. Where should the exception be caught?
- [x] A taken name returns 409, and success returns 201
- [x] **Brian's test:** `Brian` then `brian` gets a 409
- [x] Tests: invalid usernames, passwords that are too short or over 72 bytes, the stored value is a hash, and no response contains it
  - Also covers simultaneous signups for one name.

A 409 tells anyone that a username exists. That is accepted here: usernames are public in a game, and a signup form cannot hide it.

**Done when:** you can register with `curl`, and two accounts with the same password have different hashes.

---

## Part D: Login, logout and sessions

Read [section 2](security-internals.md#2-authentication-flow) and [section 4](security-internals.md#4-sessions-and-cookies) first. The section 2 exercise, a login written by hand, fits before D1.

### D1. `POST /api/auth/login`
- [x] **Brian:** a `UserDetailsService` that looks users up by lowercase username
  - Decide what goes in the session. Later phases need the user's id on every request, and the password hash should not stay there.
- [x] **Brian:** the login endpoint, using `AuthenticationManager`. Spring's own login filter does two things that a controller must do itself:
  1. **Save the `SecurityContext` to the session.** Skip it and login returns 200, but the next request is anonymous.
  2. **Change the session ID.** Skip it and session fixation is possible. The README says to verify that protection is on, but it does not run by itself for a login in your own controller.
- [x] Wrong password and unknown user return the same 401, "Invalid username or password". Map it in `GlobalExceptionHandler`, or its catch-all turns a failed login into a 500.
- [x] **Brian's test:** log in, then call `/api/auth/me` with the same session. Asserting only that login returns 200 would miss trap 1.
- [x] Tests: the session ID changes on login, logging in as `BRIAN` works, and both failures return identical bodies

### D2. `GET /api/auth/me` and `POST /api/auth/logout`
- [x] `me` returns the current user, or 401 when nobody is logged in
- [x] `logout` ends the session on the server and returns 204. Spring's default is a redirect to a login page, which makes no sense for JSON.
- [x] Test: the old session cookie does not work after logout. Deleting the cookie in the browser is not enough.

### D3. Cookie settings
- [x] Set `server.servlet.session.cookie.http-only=true` and `same-site=lax` explicitly, so they do not depend on defaults
- [x] `Secure` is needed as soon as the app runs on HTTPS (Phase 9). Make it a setting rather than code.

**Done when:** you can register, log in, call `me` and log out with `curl -c`/`-b`, and see the session ID change on login.

---

## Part E: Login throttling

- [x] **Brian:** limit repeated failed logins, returning 429
  - **Decided:** count by username and IP address together. Nobody can lock someone out from another address. An attacker with many addresses still gets a new set of attempts from each one, which is accepted for a small game.
  - **What to count by.** By username, an attacker can lock someone else out on purpose. By IP address, one attacker with many addresses gets through, and people sharing an address block each other. Behind the Vite proxy, every request appears to come from `127.0.0.1`.
  - **Memory.** An in-memory count is fine for one server, but it must have a size limit, or made-up usernames fill it.
  - **Order.** Check before hashing. BCrypt is slow on purpose, which makes login a cheap way to overload the server.
  - **Clock.** Pass in a `Clock`, so tests do not have to wait.
- [x] Unknown usernames are throttled exactly like real ones, or the 429 reveals which names exist
- [x] **Brian's test:** the limit applies, then expires
- [x] Test: a successful login resets the count

**Done when:** a loop of wrong passwords starts getting 429, and a correct login works again after the wait.

---

## Part F: Frontend

### F1. `http.ts` and the API client ✅
- [x] Throw an `ApiError` that carries the status, so callers can tell 401 from 409
- [x] Handle an empty response. `request()` always parsed JSON, so the 204 from logout would have thrown.
- [x] `authApi.ts`: `register`, `login`, `logout`, `me`
- [x] The README step says to send `credentials: 'include'`. Left out, because it isn't needed while Vite's proxy keeps everything on one origin: `fetch` already sends cookies to the same origin.

### F2. `useAuth`
- [x] **Brian:** a context that holds the current user and offers `login`, `register` and `logout`
  - There are three states, not two: logged in, logged out, and **not known yet**. Without the third, a refresh flashes the login page at someone who is logged in.
  - A 401 means different things: from `me` it means "logged out", from `login` it means "wrong password", and from anything else it means "your session ended". A single redirect in `http.ts` cannot tell these apart, so decide where each is handled.
  - A failed `me` because the backend is down is not the same as being logged out.
  - **Decided:** a failed `login`, `register` or `logout` goes back to the caller and leaves the state alone. `register` does not log the new user in.
  - **Still open:** the "your session ended" 401. No page calls another endpoint that needs a login until Phase 4, so handle it there.
- [x] **Brian's test** (written by Claude at Brian's request): a refresh with a valid session never shows the login page

### F3. Pages and routes ✅
- [x] Add React Router, with login and register pages and a header showing who is logged in
- [x] **Brian:** `RequireAuth`, a wrapper for pages that need a login. It is for convenience only: the server's 401 is the protection.
  - `/lobby` is a placeholder until Phase 4, so there is a page to protect.
  - **Decided:** the page to return to is kept in React Router's `location.state`, not in a `?next=` parameter. Anyone can write a link with `?next=`, which risks an open redirect. A link cannot set `location.state`.
- [x] **Brian:** the login page's submit logic
- [x] After registering, go to the login page with a message, and still return to the protected page after logging in
- [x] Use `autocomplete="username"`, `current-password` and `new-password`, so password managers work
- [x] Tests: each form shows the server's error, and a protected page sends you to login and back

**Done when:** you can register, refresh and still be logged in, log out, and be sent to login from a protected page.

---

## Part G: Wrap up
- [ ] Work through the exercises you want from sections 2, 3 and 4. "See it break" work goes on a throwaway branch.
- [ ] Tick the Phase 2 boxes in the README, and the finished rows of its security checklist
- [ ] Add a learning log entry, or note that you skipped it
- [ ] Commit after each part, not once at the end

---

## Later (not Phase 2)
- CSRF protection (Phase 3)
- Checking what a user may do, as opposed to who they are (Phase 4)
- Password reset and email addresses. Neither is in the plan, and an email column can be added with a migration.
