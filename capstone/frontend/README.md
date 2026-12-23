# Task Manager: Frontend

The React frontend for the TPSD capstone. It implements the Task Manager described in
[`../specs/01-product-spec.md`](../specs/01-product-spec.md) and talks to the backend only
through the contract in [`../specs/02-openapi.yaml`](../specs/02-openapi.yaml).

**Stack:** Vite · React 18 · TypeScript (strict) · React Router 6 · Axios · Material UI 6 ·
Vitest · React Testing Library · MSW · ESLint · Prettier

| Feature                                                               | Where                                                      | Spec                   |
| --------------------------------------------------------------------- | ---------------------------------------------------------- | ---------------------- |
| Register with client-side limits (username 3–50, password 8–100)      | `pages/RegisterPage.tsx`                                   | FR-1, US-1             |
| Log in, keep the JWT in `AuthContext` + `localStorage`                | `pages/LoginPage.tsx`, `context/`                          | FR-2, US-2             |
| Bearer token on every request; a 401 logs out and returns to `/login` | `services/apiClient.ts`                                    | NFR-1                  |
| Create, edit and delete tasks (delete asks first)                     | `components/TaskFormDialog.tsx`, `pages/DashboardPage.tsx` | FR-3, FR-5, US-3, US-5 |
| Filter by status, sort by `dueDate` or `createdAt`                    | `components/TaskFilters.tsx`, `hooks/useTasks.ts`          | FR-4, US-4             |
| Summary cards and highlighted overdue tasks                           | `components/SummaryCards.tsx`, `components/TaskItem.tsx`   | FR-7, US-6             |
| Backend `ErrorResponse` (and `fieldErrors`) shown in the UI           | `services/apiError.ts`                                     | NFR-2                  |

---

## Run it in development

You need Node 20 or newer, and the backend running on `http://localhost:8080`.

```bash
# 1. Start the database and the backend (from capstone/)
docker compose up -d db backend      # or run the backend from your IDE

# 2. Start the frontend
cd frontend
npm ci
npm run dev                          # http://localhost:5173
```

The Vite dev server proxies every `/api/...` request to `http://localhost:8080`
(see `vite.config.ts`), so the browser sees a single origin and you need no CORS setup.

**Pointing at another API.** The app calls the relative path `/api` by default. To use a
different origin, copy `.env.example` to `.env.local` and set `VITE_API_BASE_URL`, for example
`VITE_API_BASE_URL=https://api.example.com/api`. That origin must allow your frontend in its CORS
settings.

## Test, lint and build

```bash
npm test               # Vitest in watch mode
npm test -- --run      # single run, as in CI
npm run test:coverage  # coverage report in coverage/
npm run lint           # ESLint, zero warnings allowed
npm run format         # Prettier
npm run build          # type-check (tsc -b) and production bundle in dist/
npm run preview        # serve dist/ locally
```

The tests render the **whole app** (routes, auth, theme) inside a `MemoryRouter` and fake the
backend with [MSW](https://mswjs.io/). The MSW handlers in `src/test/handlers.ts` follow the
OpenAPI contract and store tasks in a small in-memory table (`src/test/db.ts`). Because the tests
mock the network rather than our own modules, they exercise the real Axios client, interceptors,
services and hooks. A request the tests did not expect fails the test (`onUnhandledRequest: 'error'`).

| Test file                            | What it proves                                                                                                        |
| ------------------------------------ | --------------------------------------------------------------------------------------------------------------------- |
| `pages/LoginPage.test.tsx`           | Login success, wrong password (401), required fields, server errors, return to the requested page                     |
| `pages/RegisterPage.test.tsx`        | Registration, spec limits, 409 conflict, backend `fieldErrors`                                                        |
| `pages/DashboardPage.test.tsx`       | Summary cards, overdue highlight, status filter, sort, create, validation, edit, delete confirmation, error and retry |
| `components/ProtectedRoute.test.tsx` | Redirect to `/login`, expired token, 401 logs out, log out button                                                     |
| `services/apiClient.test.ts`         | Bearer header, 401 handling, `ErrorResponse` mapping, network errors                                                  |
| `utils/validation.test.ts`           | Boundary values for every spec limit                                                                                  |

## Run it in Docker

```bash
docker build -t taskmanager-frontend .
docker run --rm -p 5173:80 taskmanager-frontend
```

The `Dockerfile` has two stages. `node:20-alpine` runs `npm ci` and `npm run build`, and then
`nginx:alpine` serves `dist/`. The `nginx.conf` file:

- serves the SPA with a history fallback, so a refresh on `/dashboard` still works;
- proxies `/api/` to `http://backend:8080`, the backend's docker-compose service name;
- caches the fingerprinted `/assets/` for a year and never caches `index.html`;
- answers `/healthz` for the container health check.

In practice you rarely run it alone. From `capstone/`, `docker compose up --build` starts the
database, the backend and this container, and the app is on <http://localhost:5173>.

---

## Folder structure

```
frontend/
├── Dockerfile, nginx.conf, .dockerignore   # production image
├── vite.config.ts                          # dev server, /api proxy, Vitest config
├── eslint.config.js, .prettierrc.json      # code style
└── src/
    ├── main.tsx            # entry point: theme, BrowserRouter, <App/>
    ├── App.tsx             # route table: public, protected and fallback routes
    ├── theme.ts            # MUI theme
    ├── types/              # TypeScript mirror of the OpenAPI schemas (api.ts)
    ├── services/           # the ONLY code that talks HTTP
    │   ├── apiClient.ts    #   one Axios instance plus the JWT and 401 interceptors
    │   ├── authService.ts  #   /api/auth/*
    │   ├── taskService.ts  #   /api/tasks*
    │   ├── apiError.ts     #   turns any failure into { status, message, fieldErrors }
    │   └── tokenStorage.ts #   session persistence in localStorage
    ├── context/            # AuthContext (shape) and AuthProvider (session state)
    ├── hooks/              # useAuth, useTasks, useTaskSummary, and the generic useAsync
    ├── components/         # reusable UI: layout, route guards, task list, dialogs, filters
    ├── pages/              # one component per route: Login, Register, Dashboard, NotFound
    ├── utils/              # pure functions: validation rules and display formatting
    └── test/               # MSW server, handlers, in-memory db, renderApp() helper
```

The rules behind the layout, which are also in [`../AGENTS.md`](../AGENTS.md):

- **Components never import Axios.** Pages call hooks or services, and services call `apiClient`.
  To swap Axios for `fetch`, you change one folder.
- **Types come from the contract.** `types/api.ts` mirrors `02-openapi.yaml` field for field. If the
  API changes, change the spec first, then the backend, then this file.
- **Validation mirrors the spec but does not replace the server.** `utils/validation.ts` gives fast
  feedback, and the backend's `fieldErrors` are still shown when they arrive.
- **The auth layer does not depend on React.** `apiClient` exposes `setUnauthorizedHandler()`, and
  `AuthProvider` registers a handler that ends the session. `ProtectedRoute` then redirects to `/login`
  and remembers where the user was.

---

## Chapter links

| Book chapter                                                   | How this folder relates                                                                                                                                                                                                                                                                                                                          |
| -------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Ch 1, Step 3: "Frontend Generation"**                        | The original prompt asks for login and registration pages, a dashboard, create/edit/delete tasks, Axios, form validation, Material UI and a `components/ pages/ services/ hooks/` structure. This folder is one strong answer to it. To regenerate it from the spec, use [`../prompts/04-phase3-frontend.md`](../prompts/04-phase3-frontend.md). |
| **Ch 1, Step 4: "Iterative Improvement" (enhancement prompt)** | Filtering by status, sorting by due date, loading indicators (`LinearProgress`, skeletons, button spinners) and responsive layout (`xs`/`sm`/`md` breakpoints, a full-screen dialog on phones).                                                                                                                                                  |
| **Ch 1, Step 5: "Frontend Tests"**                             | The book names Jest. This project uses **Vitest**, which has a Jest-compatible API (`describe`, `it`, `expect`, `vi.fn`) and shares Vite's config. The login flow, task creation and API mocking are all covered with MSW.                                                                                                                       |
| **Ch 7: React**                                                | Function components and hooks, context for cross-cutting state (`AuthContext`), custom hooks that hide data fetching (`useTasks`), controlled forms, route guards with React Router, and component composition (`DashboardPage` assembles small presentational components).                                                                      |
| **Ch 2: Running tests in parallel**                            | Vitest runs each test file in its own worker by default. Every test starts from a clean state (`afterEach` resets MSW handlers, the in-memory db and `localStorage`), so files never depend on each other and can run in parallel safely. Try `npx vitest run --pool=threads --maxWorkers=4` and compare the time with `--no-file-parallelism`.  |

---

## Exercises for the reader

Each exercise has acceptance criteria and a starting prompt for your coding agent. Work on a
branch, run `npm run lint && npm test -- --run && npm run build` before you call it done, and
review the agent's diff yourself.

### 1. Dark mode toggle

**Acceptance criteria**

- An icon button in the app bar switches between light and dark themes. Its accessible name says
  what it will do, for example "Switch to dark mode".
- The first visit follows the OS setting (`prefers-color-scheme`). After that, the user's choice is
  kept in `localStorage` and survives a reload.
- Overdue highlighting and status chips stay readable in both modes (contrast ≥ 4.5:1).
- A test toggles the theme and asserts that the choice is persisted.

**Suggested agent prompt**

```
Act as agents/frontend-dev.md. Read AGENTS.md and capstone/frontend/README.md.
Add a dark mode toggle to capstone/frontend:
- Create src/context/ColorModeContext.ts and a ColorModeProvider that builds the MUI theme from
  src/theme.ts for 'light' | 'dark'. The initial value comes from localStorage, falling back to
  prefers-color-scheme.
- Add an IconButton to AppLayout (Brightness4 / Brightness7 icons) with an aria-label that names the action.
- Replace the hard-coded overdue background in TaskItem with a theme-aware value (alpha(theme.palette.error.main, ...)).
- Add a Vitest + RTL test that toggles the mode and checks localStorage.
Do not change the API layer. Show me the plan before you edit files.
```

### 2. Optimistic updates

**Acceptance criteria**

- Deleting a task removes it from the list **immediately**, before the server answers.
- Changing a task's status from the list (add a quick "Mark done" action) updates the UI immediately.
- If the request fails, the UI rolls back to the previous state and shows the backend's error message.
- The summary cards stay consistent with the list after success and after rollback.
- Tests cover the success path and the rollback path (use `server.use()` to make the request fail).

**Suggested agent prompt**

```
Act as agents/frontend-dev.md. Read specs/02-openapi.yaml and capstone/frontend/src/hooks/.
Implement optimistic updates in capstone/frontend:
- Extend useTasks so it returns setData (or a reducer dispatch) and exposes optimisticRemove(id) and
  optimisticUpdate(task) helpers that apply the change locally, call taskService, and roll back on error.
- Use them in DashboardPage for delete and for a new "Mark done" IconButton in TaskItem
  (PUT /api/tasks/{id} with the full TaskRequest and status DONE).
- On failure, restore the previous list and show toApiError(err).message in the Snackbar.
- Add tests: immediate removal before the response (delay the MSW handler), and rollback when the handler returns 500.
Explain the race conditions you considered (for example a delete while a filter reload is in flight).
```

### 3. End-to-end test with Playwright

**Acceptance criteria**

- `npm run e2e` runs Playwright against the real stack started by `docker compose up` (frontend on
  `http://localhost:5173`).
- One scenario registers a new random user, logs in, creates a task with a past due date, sees it
  marked overdue, filters to "To do", edits it to "Done", deletes it, and logs out.
- The test uses role-based locators (`getByRole`, `getByLabel`) and no CSS selectors.
- It runs headless in CI and saves a trace on failure.

**Suggested agent prompt**

```
Act as agents/qa-engineer.md. Read specs/01-product-spec.md (US-1..US-6) and capstone/frontend/README.md.
Add Playwright e2e tests to capstone/frontend:
- npm i -D @playwright/test; create playwright.config.ts with baseURL http://localhost:5173,
  trace 'retain-on-failure', and chromium only. Add the script "e2e": "playwright test".
- Put tests in e2e/ (exclude that folder from Vitest and from tsconfig.app.json).
- Write e2e/task-lifecycle.spec.ts covering register → create overdue task → filter → edit → delete → logout,
  using a unique username per run.
- Use only getByRole/getByLabel/getByText locators.
- Document how to run it in the README, and propose (do not apply) a CI job that runs it after docker compose up.
```

### 4. Accessibility audit and fixes

**Acceptance criteria**

- Running [axe](https://github.com/dequelabs/axe-core) on the Login, Register and Dashboard pages
  (and with the task dialog open) reports **zero** serious or critical violations.
- Every interactive control can be reached and used with the keyboard alone, and focus returns to
  the triggering button when a dialog closes.
- Loading and result messages are announced to screen readers (for example, "Task created" in a
  live region).
- The overdue state is not conveyed by colour alone. (It already has an "Overdue" chip; keep it that way.)
- Automated checks run in the test suite with `vitest-axe` or `jest-axe`.

**Suggested agent prompt**

```
Act as agents/frontend-dev.md together with agents/qa-engineer.md. Audit capstone/frontend for accessibility (WCAG 2.2 AA).
1. First, add vitest-axe and write tests that render LoginPage, RegisterPage, DashboardPage and the open
   TaskFormDialog through src/test/renderApp.tsx and assert no axe violations. Run them and list every
   violation with its WCAG rule. Do not fix anything yet.
2. Propose fixes ranked by severity, and wait for my approval.
3. Apply the approved fixes: labels, heading order, focus management, live-region announcements, contrast.
Keep all existing tests green.
```
