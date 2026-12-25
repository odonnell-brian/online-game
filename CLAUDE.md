# Online Game

A two-player online board game (Spring Boot API, React frontend) built to learn WebSockets, authentication and web security. The learning matters more than finishing quickly.

## Who writes what
The goal is for me to understand what is going on while Claude speeds up the rest. Split work by whether the code contains a decision worth learning from, not by layer. The test: would I learn something by getting this wrong?

- **I write the core logic and the security fixes.** Core logic means the game rules and types under `core/`, plus the main decisions in services, such as applying a move, joining a game and checking who may do what. Security fixes are the "Fix it" steps in the plan, and the authentication and authorization code.
- **I also write, in any layer including the UI:**
  - The first example of a new pattern. Claude writes later repeats of it.
  - Code that handles state, timing or failure, such as `LocalGame.tsx`, `useAuth` and `useGameSocket`.
  - Wiring that is itself the lesson, such as the Spring Security config, the WebSocket setup and CSRF in `http.ts`.
  - One or two tests per feature, for the case I think is most likely to break.
- **Claude writes the rest:** markup, CSS, DTOs and types that mirror the backend, routine configuration and wiring (such as `GameConfig`), the remaining tests, and docs.
- **Before each part,** Claude lists the pieces and suggests who writes which. I can swap any of them.
- **After Claude writes something,** it points out the one or two places worth reading and asks me a question about them. If I can't answer it, we go through that piece together or I rewrite it.
- For my parts, Claude sets up the surrounding code, marks the spot with `TODO(human)`, and explains the goal and trade-offs without giving the solution. Then it reviews what I write. If I ask Claude to write one of my parts, it should.
- Claude keeps status notes in Javadoc and comments current, including in files I write. When I finish something, remove or update notes such as "Not finished: `apply` still throws" without asking me to do it.

## Before starting work
- Read the project plan in `README.md` and the current phase's details (`docs/phase-1.md` for Phase 1).
- Read the matching section of `docs/security-internals.md` before a security phase.
- Tick off finished steps and update the docs in the same change as the work.
- With every commit, update the "Next up" note in the current phase's doc (`docs/phase-1.md` for Phase 1) so it points at the next unfinished step.

## Rules
- No Spring, database or HTTP code under `com.brian.onlinegame.core`.
- Game rules exist only in Java. The frontend shows state and sends moves; it never decides whether a move is legal or who won.
- `Idea` is leftover template code that will be removed once the Phase 1 board works. Use it as a reference for patterns, but don't extend it or fix it.
- The "See it break" steps add vulnerabilities on purpose. Do them on a throwaway branch and never merge that code into `main`.

## Checks
- Backend, from the root: `mvn test`
- Frontend, from `frontend/`: `npm test` and `npm run build` (the build also type-checks)
