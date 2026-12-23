# Task Manager: Product Specification (SDD source of truth)

> Book: Chapter 1, "Spec Driven Development (SDD)" and "A Real Project Walkthrough: Task Management System".
> Every agent prompt in `../prompts/` and every agent in `../.claude/agents/` must work from this spec. To change the app, **change the spec first**.

## 1. Business goal
Give individuals one secure place to track their tasks: create them, see them, filter them and finish them.

## 2. Users and roles
- **User**: registers, logs in, and manages **only their own** tasks.

## 3. Functional requirements
| ID | Requirement |
|---|---|
| FR-1 | A visitor can register with a username (3–50 characters, unique) and a password (8–100 characters). |
| FR-2 | A registered user can log in and receive a JWT access token, valid for 60 minutes by default. |
| FR-3 | A logged-in user can create a task with a title (1–120 characters, required), a description (≤ 2000 characters, optional), a status (`TODO`, `IN_PROGRESS` or `DONE`, defaulting to `TODO`) and a due date (ISO date, optional). |
| FR-4 | A user can list their tasks, filter them by `status`, and sort them by `dueDate` or `createdAt`, ascending or descending. |
| FR-5 | A user can view, update or delete one of their own tasks. |
| FR-6 | A user cannot read, update or delete another user's task. The API answers **404**, so the task's existence is not revealed. |
| FR-7 | The dashboard shows counts by status and highlights overdue tasks (due date before today and status ≠ `DONE`). |

## 4. Non-functional requirements
| ID | Requirement |
|---|---|
| NFR-1 | **Security:** passwords are hashed with BCrypt, the API is stateless with JWT, all `/api/tasks/**` endpoints require authentication, CORS is restricted to configured origins, and no secrets are committed. |
| NFR-2 | **Errors:** every error uses one JSON shape, `{ "status", "error", "message", "path", "timestamp", "fieldErrors"? }`. |
| NFR-3 | **Quality:** backend line coverage is at least 70% (JaCoCo), tests pass in CI, and frontend components have tests. |
| NFR-4 | **Operability:** health is reported at `/actuator/health`, configuration comes from environment variables, and logs are structured. |
| NFR-5 | **Portability:** `docker compose up` runs the full stack locally. |
| NFR-6 | **Performance:** task list p95 under 300 ms for 1,000 tasks per user on a small instance. |

## 5. User stories and acceptance criteria
**US-1 Register.** *As a visitor I want to create an account so that I can keep my own tasks.*
- Given a new username and a valid password, POST `/api/auth/register` returns 201 and a token.
- Given a username that already exists, it returns 409.
- Given a password shorter than 8 characters, it returns 400 with a `fieldErrors.password` entry.

**US-2 Log in.** *As a user I want to log in so that I can access my tasks.*
- Valid credentials return 200 with `{ token, tokenType: "Bearer", expiresIn, username }`.
- Invalid credentials return 401.

**US-3 Create a task.**
- A valid body returns 201 with the task, and the `Location` header points to `/api/tasks/{id}`.
- A missing title returns 400.

**US-4 List and filter tasks.**
- `GET /api/tasks?status=TODO&sort=dueDate,asc` returns only my TODO tasks, ordered by due date.

**US-5 Update or delete a task.**
- PUT replaces the editable fields and returns 200. DELETE returns 204.
- Another user's task id returns 404.

**US-6 Dashboard.**
- `GET /api/tasks/summary` returns `{ todo, inProgress, done, overdue }` for my tasks.

## 6. Data model
```
users(id BIGSERIAL PK, username VARCHAR(50) UNIQUE NOT NULL, password_hash VARCHAR(100) NOT NULL, created_at TIMESTAMPTZ NOT NULL)
tasks(id BIGSERIAL PK, user_id BIGINT NOT NULL FK→users(id) ON DELETE CASCADE,
      title VARCHAR(120) NOT NULL, description VARCHAR(2000), status VARCHAR(20) NOT NULL DEFAULT 'TODO',
      due_date DATE, created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL)
INDEX tasks(user_id, status), tasks(user_id, due_date)
```
Migrations are managed with Flyway (`V1__init.sql`).

## 7. API contract
See [`02-openapi.yaml`](02-openapi.yaml), which is the binding contract.

## 8. Technical stack
- Backend: Java 21, Spring Boot 3.3.x (Web, Security, Data JPA, Validation, Actuator), PostgreSQL 16, Flyway, jjwt, JUnit 5, Mockito, MockMvc and Testcontainers.
- Frontend: React 18, TypeScript, Vite, React Router, Axios, Material UI, Vitest and React Testing Library.
- DevOps: Docker, Docker Compose, GitHub Actions, and Terraform for AWS (VPC, EC2, RDS, S3 with CloudFront).

## 9. Out of scope for v1
Sharing tasks, refresh tokens (listed as an exercise), email reminders (an exercise) and roles beyond User.
