# Frontend Guide: React + TypeScript + Vite

A single-page app built with React 19, TypeScript 7 (strict mode), and Vite 8. It talks to the Spring Boot backend over JSON. This guide covers the layout, the entry points, and how each piece connects to its tooling.

## 1. General structure

```
online-game/
├── package.json                  Root runner: npm run setup / npm run dev
└── frontend/
    ├── package.json              Frontend dependencies and scripts
    ├── index.html                HTML shell, the real browser entry
    ├── vite.config.ts            Dev server, React plugin, /api proxy
    ├── tsconfig.json             TypeScript settings (strict)
    └── src/
        ├── main.tsx              JavaScript entry: mounts React
        ├── App.tsx               Page shell, renders LocalGame
        ├── api/
        │   ├── http.ts           Generic request<T>() fetch helper
        │   ├── authApi.ts        Register, login, logout and current user calls
        │   └── localGameApi.ts   New game and move calls
        ├── auth/useAuth.tsx      Who is logged in, plus login, register and logout (not used by App yet)
        ├── component/
        │   ├── LocalGame.tsx     Local game: state, requests and errors
        │   ├── GameStatus.tsx    Whose turn it is, or how the game ended
        │   ├── Board.tsx         Draws the tic-tac-toe board
        │   └── ticTacToeLabels.ts  X and O, indexed by seat
        ├── util/errorUtils.ts    Turns anything thrown into a message to show
        ├── types/                Types mirroring the backend DTOs
        └── styles.css            Global styles
```

The split is intentional. **Components** own UI and state, **`api/`** owns network calls, and **`types/`** owns the data shapes. Components never call `fetch` directly, which keeps them easy to read and easy to change when the API changes.

## 2. Entry points

### Browser entry: `index.html`

Vite serves `index.html` as the page. It contains a `<div id="root">` and a `<script type="module" src="/src/main.tsx">` tag. Vite compiles the TypeScript on the fly in dev, so the browser receives plain modules.

### JavaScript entry: `src/main.tsx`

Imports `App` and the stylesheet, then calls React's `createRoot(document.getElementById('root')!).render(<App />)`. This is the only place React is attached to the page.

### Application entry: `src/App.tsx`

The root component. It renders the page heading and `LocalGame`, which plays a hot-seat game through `/api/local`.

### Developer entry: npm scripts

| Command | Where | What it does |
| --- | --- | --- |
| `npm run setup` | repo root | Installs root and frontend dependencies |
| `npm run dev` | repo root | Starts Spring Boot and Vite together via `concurrently` |
| `npm run dev` | `frontend/` | Starts only the Vite dev server on port 5173 |
| `npm run build` | `frontend/` | Type-checks with `tsc --noEmit`, then builds to `dist/` |
| `npm test` | `frontend/` | Runs the Vitest unit tests once (`npm run test:watch` for watch mode) |

### Tests

Tests use **Vitest** (configured in the `test` block of `vite.config.ts`) with **React Testing Library** in a jsdom environment. Test files sit next to the code they cover as `*.test.ts(x)`. `src/test/setup.ts` adds the jest-dom matchers and cleans up after each test, and `src/test/fixtures.ts` has `makeLocalGame()` and `jsonResponse()` helpers. API tests stub the global `fetch`. `LocalGame` tests mock the `localGameApi` module with `vi.mock`.

## 3. How the pieces connect to the frameworks

### React

- **State.** `LocalGame` uses `useState` for `game`, `error` and `loading`. Whether the board is disabled is worked out from them, not stored.
- **Loading data.** `useEffect(..., [])` runs once after the first render and starts a new game.
- **Moves.** A click calls `localGameApi.move(game, square)`, and the server's response replaces `game`. The frontend never decides whether a move is legal or who won.
- **Requests in flight.** The board and the "New game" button are disabled until the request finishes, whether it succeeds or fails.
- **Rendering.** `Board` and `GameStatus` hold no state. They draw what `LocalGame` passes them.

### TypeScript

- `tsconfig.json` has `strict: true`, `jsx: react-jsx` (no need to import React in each file), and `noEmit` because Vite does the compiling and `tsc` is only used for checking.
- `types/localGameTypes.ts` mirrors the backend DTOs in `model/`, and must be kept in sync with them by hand. If the backend changes a field, change it here and the compiler will point to the places that need to change.
- `api/http.ts` provides a generic helper, `request<T>()`, so each function in `localGameApi.ts` states its return type. It casts the JSON to that type and does not check it at runtime.

### Vite

- **Dev server.** `vite.config.ts` registers `@vitejs/plugin-react` for JSX transforms and fast refresh, so edits appear in the browser without a full reload.
- **Build.** `vite build` bundles to `frontend/dist/`.

### Connection to the backend

The browser only ever talks to Vite on port 5173. Vite's `server.proxy` forwards anything starting with `/api` to `http://localhost:8080`:

```
Browser  →  http://localhost:5173/api/local/new
  Vite proxy  →  http://localhost:8080/api/local/new
  Spring Boot  →  JSON response  →  back to the browser
```

Because the browser sees one origin, **no CORS configuration is needed** on the backend. Code calls relative URLs such as `/api/local/new`, never a hard-coded host.

### Error handling path

- `request()` in `api/http.ts` checks `res.ok`. On failure it parses the backend's problem response and throws an `ApiError` using the first field error (such as `"cells must contain exactly 9 squares"`), then `detail`, then a generic status string. Its `status` lets callers tell a 401 from a 409. If `fetch` gets no answer at all, it throws its own `TypeError`.
- A 204 has no body, so `request<void>()` returns `undefined`.
- `LocalGame` catches failures from loading and moving, and stores the message in `error`, which renders in red (`role="alert"`) below the board. The board keeps its last state, so the players can carry on. Each new request clears the previous error.

### Root runner

The root `package.json` depends on `concurrently` and defines `dev` as two processes: `mvn spring-boot:run` (labelled `api`) and `npm --prefix frontend run dev` (labelled `web`).

## 4. Common changes

| Task | Where to change |
| --- | --- |
| New field in a response | The Java DTO, then `types/localGameTypes.ts` |
| New API call | Add a typed function in `api/localGameApi.ts`, or a new file for a new feature, call it from a component |
| Multiple pages | Add `react-router-dom` and move `App` content into route components |
| Different styling | Edit `styles.css`, or add a CSS library through npm |

## 5. Talking points and tradeoffs

- **State in one component.** All game state lives in `LocalGame`. It can move into a custom hook if another screen needs it.
- **Local state only.** `useState` is enough here. A library like React Query would add caching, retries, and refetching if the app grew.
- **Optimistic vs confirmed updates.** The board updates after the server responds. That is simple and always correct, at the cost of a short delay.
- **Hand-written types.** They can drift from the backend. Generating types from an OpenAPI spec solves this and is a good answer if asked about scaling.
- **Production serving.** Run `npm run build` in `frontend/` and copy `dist/` into the backend's `src/main/resources/static/` so Spring serves the app itself. Alternatively, deploy the frontend separately and add CORS to the backend.
- **UX gap.** Rejected moves show the raw code, such as `SQUARE_OCCUPIED`, because `request()` keeps only the message and drops the `reason` property.
