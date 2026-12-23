# Phase 3: Frontend

**Agent:** `frontend-dev` · **Skill:** `write-unit-tests` · **Output:** `frontend/` · **Tag:** `phase-3-frontend`

> Source: Ch 1, Step 3 "Frontend Generation" (React frontend prompt) and Phase 2 "Frontend Agent". Adapted: Vite, Vitest, and the API types come from the OpenAPI contract.

## Prompt from the book (adapted)
```
Create a React application using TypeScript for the task management system.

Requirements:
- Login and registration pages
- Dashboard showing task list
- Create, edit, delete tasks
- API integration with backend
- Axios for HTTP calls
- Form validation
- Clean UI using Material UI

Structure:
- components/
- pages/
- services/
- hooks/

Include proper state management and error handling.
```

## Stronger version
```
Act as agents/frontend-dev.md. Read AGENTS.md, specs/01-product-spec.md (US-1..US-6, FR-7) and specs/02-openapi.yaml.
Create capstone/frontend: Vite + React 18 + TypeScript (strict) + React Router + Axios + Material UI + Vitest + React Testing Library.

Structure: src/{pages,components,hooks,services,context,types,utils,test}.
- types/api.ts mirrors OpenAPI schemas exactly (Task, TaskRequest, TaskStatus, TaskSummary, AuthResponse, ErrorResponse).
- services/apiClient.ts: one Axios instance, baseURL "/api", request interceptor adds Bearer token, response interceptor on 401
  clears the token and redirects to /login. services/authService.ts, services/taskService.ts — the only modules that call HTTP.
- context/AuthProvider + hooks/useAuth, hooks/useTasks (list + filter/sort state, loading/error), hooks/useTaskSummary.
- pages: LoginPage, RegisterPage, DashboardPage (summary cards, overdue highlight, task list with filter by status and
  sort by dueDate/createdAt). components/TaskFormDialog (create/edit with validation: title 1–120, description ≤ 2000).
- ProtectedRoute redirects to /login without a token.
- Show ErrorResponse.message and map fieldErrors onto form fields.
- Loading, empty and error states on every async view; accessible labels; overdue shown with icon + text.
- vite.config.ts: dev server proxy /api → http://localhost:8080; build output dist/.
- package.json scripts: dev, build, lint (eslint), test (vitest).
- Dockerfile: multi-stage, nginx serving dist on port 80, proxy /api/ → http://backend:8080, SPA fallback to index.html.
Tests: login success/failure, register validation, task form validation, filter change calls service with status, dashboard counts.
Verification: run `npm ci && npm run lint && npm test -- --run && npm run build` and paste the results.
```

## What to check in the output
- [ ] `npm run lint`, `npm test -- --run` and `npm run build` are all green.
- [ ] `grep -rn "axios" src/ | grep -v services/` returns nothing.
- [ ] `grep -rn "localhost:8080" src/` returns nothing. Only relative `/api` paths are used.
- [ ] Log in, refresh the page, and check that you stay logged in. Let the token expire (set `APP_JWT_EXPIRATION_MINUTES=1`) and check that you are redirected to login.
- [ ] Submit an empty title and see the field error. Submit a 121-character title and see the server's `fieldErrors` mapped onto the field.
- [ ] Keyboard only: can you create a task without a mouse?
- [ ] Type check: field names match the OpenAPI schemas (`dueDate`, not `due_date`).

```bash
git add frontend && git commit -m "Phase 3: React frontend from spec" && git tag phase-3-frontend
```
