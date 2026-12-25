# Phase 1 work breakdown: local game, no networking

The detailed steps and decisions for Phase 1 of the [project plan](../README.md#project-plan). Unticked steps are planned, not built.

Steps run in order, and each ends with something you can run or test. Paths follow the existing layout (`com.brian.onlinegame`, `frontend/src/{api,component,types}`).

---

## Part A: Game core (pure Java, no Spring)

**Rule: no Spring imports anywhere under `com.brian.onlinegame.core`.** That is what makes the core framework-free.

Package layout (dependencies only point from games to `model`, never back):

```
core/
  GameRules.java        the contract the platform calls
  model/                vocabulary shared by every game
  tictactoe/            one game's implementation (later: chess/ next to it)
```

### A1. Shared types in `core` and `core.model` (game-agnostic) ✅
Nothing here should mention X, O, squares, or any other tic-tac-toe concept. All written, documented, and tested.

- [x] `Seat(int index)` record: 0, 1, and so on. The compact constructor rejects negative indexes. Labels (X/O, white/black) are a display concern for each game. An index rather than an enum keeps the platform open to N-player games.
  - Optional: constants such as `Seat.of(0)` or static fields so tests read cleanly
- [x] `OutcomeReason` interface with `String code()`
- [x] `GameOutcome`: a sealed interface. Games add endings through their own `OutcomeReason` enum, not new cases; sealing keeps the kinds of outcome fixed and every `switch` exhaustive:
  - `InProgress()`
  - `Win(Seat winner, OutcomeReason reason)`, e.g. `THREE_IN_A_ROW`, later `CHECKMATE`
  - `Draw(OutcomeReason reason)`, e.g. `BOARD_FULL`, later `STALEMATE`
  - `isFinished()` default method: false only for `InProgress`
- [x] `RejectionReason` interface with `String code()`
  - [x] `CommonRejection` enum implements it (nested in `RejectionReason`): `NOT_YOUR_TURN`, `GAME_OVER`, `INVALID_SEAT`
- [x] `MoveResult<S>`: either a new state or a rejection. A sealed interface with two records:
  - `Ok<S>(S state)`
  - `Rejected<S>(RejectionReason reason)`, with no state, because the caller already has it
- [x] `GameRules<S, M>` in `core` (not `core.model`, since it's the contract, not data): `minPlayers()`, `maxPlayers()`, `initialState()`, `MoveResult<S> apply(S state, M move, Seat seat)`, `outcome(S state)`
- [x] Unit tests in `src/test/java/com/brian/onlinegame/core/model/`: `SeatTest`, `GameOutcomeTest`, `MoveResultTest`, `RejectionReasonTest` (26 tests)
  - The exhaustive-switch tests only compile because the types are sealed. Adding a case breaks them until it's handled.
  - `commonRejectionCodesAreStable` pins the codes clients match on
  - `GameRules` is tested through `TicTacToeRulesTest` (A3)

N-player scope: only the data shapes are N-ready (seat index, min/max players). Turn order, rankings, and per-player views are deferred; see the README's Phase 9.

Decision: sealed `MoveResult` vs. throwing exceptions for illegal moves. Leaning sealed: illegal moves are expected, not exceptional, and the type forces callers to handle them.

Scope: `outcome()` reports only endings the board decides. Resignation, timeouts, and forfeits are platform events for `GameService` in later phases, not rules.

### A2. Tic-tac-toe types in `core.tictactoe` ✅
- [x] `TicTacToeMove(int square)`, squares numbered 0 to 8, row by row
- [x] `TicTacToeRejection` enum implements `RejectionReason`: `SQUARE_OCCUPIED`, `OUT_OF_BOUNDS`
- [x] `TicTacToeOutcome` enum implements `OutcomeReason`: `THREE_IN_A_ROW`, `BOARD_FULL`
  - For both enums, `code()` is one line: `return name();` (same as `CommonRejection`)
- [x] `TicTacToeState(List<Cell> cells, Seat toMove)`
  - Whose turn it is belongs in the state, or "moving out of turn" can't be detected
  - Immutable: `List.copyOf` in the compact constructor, and check for exactly 9 cells
  - `Cell`: a sealed interface with `Empty` and `Marked(Seat seat)`, so only a marked cell has a seat and every `switch` must handle both. The X/O mapping lives in the frontend.
- [x] `TicTacToeRules`: `minPlayers()` and `maxPlayers()` both return 2. The rest of the class is A3.

### A3. `TicTacToeRules implements GameRules<TicTacToeState, TicTacToeMove>` ✅
Test-first, in `src/test/java/com/brian/onlinegame/core/tictactoe/TicTacToeRulesTest.java`.

- [x] Initial state: empty board, seat 0 to move
- [x] A legal move places the mark and passes the turn
- [x] `apply` does **not** change the input state
- [x] Out of bounds: `-1` and `9` are rejected with `OUT_OF_BOUNDS`
- [x] An occupied square is rejected with `SQUARE_OCCUPIED`
- [x] Out of turn (seat 1 moves first) is rejected with `NOT_YOUR_TURN`
- [x] A seat that isn't in the game (seat 2) is rejected with `INVALID_SEAT`
- [x] `minPlayers()` and `maxPlayers()` both return 2
- [x] All 8 winning lines for both seats return `Win(seat, THREE_IN_A_ROW)` (`@ParameterizedTest` + `@MethodSource`, not 16 tests)
- [x] Full board with no line returns `Draw(BOARD_FULL)`
- [x] **A win on the 9th move is a win, not a draw** (check for a win before checking whether the board is full)
- [x] Any move after the game is over is rejected with `GAME_OVER`

Check order inside `apply`: game over → seat → bounds → turn → occupied.

**Done when:** `mvn test` is green, and nothing in `core/` imports `org.springframework`.

---

## Part B: Stateless REST endpoint

### B1. DTOs in `model/` ✅
- [x] `LocalMoveRequest(List<CellDto> cells, Integer toMove, Integer square)`
- [x] `LocalGameResponse(List<CellDto> cells, int toMove, OutcomeDto outcome)`
- [x] `CellDto(Integer seat)`: the seat's index, or null for an empty square. `Cell` can't be used directly: it is sealed, so Jackson would need type annotations on it, and those don't belong in `core/`.
- [x] `OutcomeDto(Status status, Integer winner, String reason)`, where `status` is `IN_PROGRESS`, `WIN` or `DRAW`, `winner` is null unless it's a win, and `reason` is `reason.code()` (null while in progress). A flat DTO is simpler for the frontend than serializing the sealed type with Jackson type info.

Seats are plain numbers in the JSON (`"toMove": 0`). Keeps JSON shapes out of the game core.

### B2. `LocalGameController` at `/api/local` ✅
- [x] `GET /api/local/new` returns the initial state (the frontend never knows what an empty board looks like)
- [x] `POST /api/local/move` builds the state, calls `apply`, and maps the result:
  - `Ok` → 200 with the new state and outcome
  - `Rejected` → **422** `ProblemDetail` with `reason.code()` as the `reason` property. `GlobalExceptionHandler` builds it from a `MoveRejectedException`. The controller doesn't care whether the reason is common or tic-tac-toe-specific.
- [x] Register `TicTacToeRules` as a bean with `@Bean` in a small `GameConfig`, which keeps `@Component` out of `core/`

### B3. Validate untrusted input ✅
- [x] `cells` not exactly 9 entries, or containing null → 400 (not 500). The same goes for missing fields and negative seats.
- [x] Impossible boards (5 X's, 0 O's) are accepted in this phase on purpose. For the learning note: a stateless endpoint has to trust the state the client sends, which is why Phase 4 moves game state to the server.

### B4. Controller tests (`LocalGameControllerTest`, `MockMvc` like `IdeaApiControllerTest`) ✅
- [x] `new` returns an empty board
- [x] A legal move returns 200 with the updated board
- [x] An occupied square returns 422 with the reason
- [x] A malformed board returns 400

**Done when:** you can play a game by hand with `curl` or the VS Code REST client.

---

## Part C: React hot-seat board

**Next up:** remove the `Idea` feature (see Phase 0 in the README), then start Phase 2.

**Who writes what:** Brian writes `LocalGame.tsx` (C3) and the test that the board is disabled while a request is in flight. Claude writes the rest.

### C1. Types and API client ✅
- [x] `frontend/src/types/localGameTypes.ts`: `Cell`, `Seat`, `Outcome`, and the response type `LocalGameState`. `Outcome` is a union on `status`, so the compiler only allows reading a winner after a win.
- [x] A tic-tac-toe label list, `["X", "O"]`, indexed by seat (`SEAT_LABELS` in `frontend/src/component/ticTacToeLabels.ts`). This is the only place X and O exist.
- [x] `frontend/src/api/localGameApi.ts`: `newGame()` and `move(game, square)`, built on `request()` in `frontend/src/api/http.ts` (which already turns `ProblemDetail` errors into thrown `Error`s)

### C2. `Board.tsx`: purely visual ✅
- [x] Props: `cells`, `onSquareClick(square)`, `disabled`
- [x] No state and no API calls. It renders 9 buttons. Marked squares stay clickable, because only the server decides whether a move is legal.
- [x] Use `<button>`, not `<div>`, for keyboard support and so tests can query squares by role

### C3. `LocalGame.tsx`: container ✅
- [x] Holds the current game state and an error message
- [x] Calls `newGame()` on mount. A click calls `move()` and replaces the state with the server's response.
- [x] Shows the status ("X to move", "O wins", "Draw"), mapping seats to labels with the label list, plus any error and a "New game" button
- [x] Disables the board while a request is in flight (an early taste of the Phase 5 double-click race)
- [x] Check: searching the frontend for "win" or "line" should only find display strings

### C4. Frontend tests (Vitest, mock `localGameApi` like the Idea tests) ✅
- [x] `Board`: clicking a square calls `onSquareClick` with the right index
- [x] `LocalGame`: renders the board from `newGame()`
- [x] `LocalGame`: a click shows the board the server returned
- [x] `LocalGame`: an error from the server is displayed
- [x] `LocalGame`: the board is disabled while a request is in flight
- [x] `LocalGame`: the board is disabled once the game is over

### C5. Wire it in ✅
- [x] Render `<LocalGame />` from `App.tsx` (the Idea UI can stay next to it until it is removed at the end of this phase)

**Done when:** you can play a full game in the browser, including a win and a draw, and illegal clicks show the server's message.

---

## Part D: Wrap up ✅
- [x] Tick the Phase 1 boxes in the README. The learning note was skipped on purpose: little in this phase was conceptually new.
- [x] Commit after each part (A, B, C), not once at the end.

---

## Later (not Phase 1)
- The top-level `com.brian.onlinegame.model` package (Idea entities and DTOs) shares a name with `core.model`. When it fills up with JPA entities in Phase 2 and 4, consider renaming it (`entity` or `persistence`).
- Package-private visibility doesn't cross subpackages, so anything shared between `core`, `core.model` and `core.tictactoe` must be `public`.
- Remove the `Idea` template feature once the board works, before Phase 2 starts (see Phase 0 in the README).
