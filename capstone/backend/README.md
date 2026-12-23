# Task Manager backend

The Spring Boot REST API for the TPSD capstone. It answers the Chapter 1 backend prompt:

> *Spring Boot backend, Java 17+, Spring Data JPA, PostgreSQL, JWT authentication. Include REST controllers, a service layer, a repository layer, a JWT authentication filter, BCrypt password encoding, exception handling and application.yml configuration.*

It implements [`../specs/01-product-spec.md`](../specs/01-product-spec.md) and the binding contract in [`../specs/02-openapi.yaml`](../specs/02-openapi.yaml). If code and spec disagree, the spec wins.

| | |
|---|---|
| Runtime | Java 21, Spring Boot 3.3 (Web, Security, Data JPA, Validation, Actuator) |
| Database | PostgreSQL 16, schema managed by Flyway (`src/main/resources/db/migration`) |
| Auth | Stateless JWT (jjwt 0.12, HS256), BCrypt password hashes |
| Tests | JUnit 5, Mockito, MockMvc, Testcontainers, with JaCoCo enforcing at least 70% line coverage |

---

## Architecture

The code uses a classic **layered (N-tier) architecture**, organized by feature. Each layer only talks to the one below it.

```
HTTP request
   │
   ▼
┌──────────────────────────────────────────────────────────────────────┐
│ security/  JwtAuthenticationFilter → SecurityContext                 │  cross-cutting
│            RestAuthenticationEntryPoint (401), RestAccessDeniedHandler (403)
└──────────────────────────────────────────────────────────────────────┘
   │
   ▼
┌───────────────┐   DTOs (records)   ┌───────────────┐   entities   ┌──────────────────┐
│  controller   │ ─────────────────▶ │    service    │ ───────────▶ │    repository    │ ──▶ PostgreSQL
│ HTTP mapping, │                    │ business rules│              │ Spring Data JPA, │
│ validation    │ ◀───────────────── │ ownership,    │ ◀─────────── │ always scoped by │
└───────────────┘   TaskResponse     │ overdue, sort │              │ user id          │
        │                            └───────────────┘              └──────────────────┘
        ▼
common/error/GlobalExceptionHandler  →  one JSON error shape for every failure (NFR-2)
```

```
src/main/java/com/tpsd/taskmanager
├── TaskManagerApplication.java
├── config/          JwtProperties, CorsProperties (typed env config), ClockConfig (injectable "now")
├── security/        SecurityConfig, JwtService, JwtAuthenticationFilter, UserPrincipal,
│                    AppUserDetailsService, RestAuthenticationEntryPoint, RestAccessDeniedHandler
├── auth/            AuthController, AuthService, User (entity), UserRepository, dto/
├── task/
│   ├── controller/  TaskController: thin HTTP adapter
│   ├── service/     TaskService (rules), TaskSort (parses ?sort=)
│   ├── repository/  TaskRepository (every query takes userId), StatusCount projection
│   ├── entity/      Task (owns the overdue rule), TaskStatus
│   └── dto/         TaskRequest, TaskResponse, TaskSummaryResponse
└── common/error/    ErrorResponse, GlobalExceptionHandler, ErrorResponseWriter, exceptions
```

Design decisions worth noticing:

- **Entities never leave the service layer.** Controllers return records (`TaskResponse`, `AuthResponse`), so the API contract cannot change by accident when a column is added.
- **Ownership is enforced in the data access path.** `TaskRepository` has no "find any task by id" method that the service uses. Every lookup is `...ByIdAndUserId`, so another user's task looks exactly like a missing one and the API answers **404** (FR-6).
- **`overdue` is computed, not stored.** `Task.isOverdue(today)` holds the rule (due date before today and status not `DONE`). The service passes "today" from an injected `Clock` in the zone set by `APP_TIMEZONE` (default `UTC`). That makes the rule testable and keeps it correct across time zones.
- **Stateless security.** There is no HTTP session and no CSRF token, because there is no cookie to protect. The JWT filter only *authenticates*. Spring Security's authorization step decides, and the entry point writes a 401 in the spec's error shape.
- **Flyway owns the schema.** Hibernate runs with `ddl-auto: validate`, so a mismatch between entities and migrations fails at startup instead of in production.

### API at a glance

| Method and path | Auth | Success | Errors |
|---|---|---|---|
| `POST /api/auth/register` | public | 201 `AuthResponse` | 400, 409 |
| `POST /api/auth/login` | public | 200 `AuthResponse` | 400, 401 |
| `GET /api/tasks?status=&sort=` | bearer | 200 `Task[]` | 400, 401 |
| `POST /api/tasks` | bearer | 201 `Task` and `Location` | 400, 401 |
| `GET /api/tasks/summary` | bearer | 200 `TaskSummary` | 401 |
| `GET` / `PUT` / `DELETE /api/tasks/{id}` | bearer | 200 / 200 / 204 | 400, 401, 404 |
| `GET /actuator/health` | public | 200 `{"status":"UP"}` | |

`sort` takes `dueDate` or `createdAt` with `asc` or `desc`, for example `dueDate,asc`. The default is `createdAt,desc`. Tasks without a due date sort last.

Every error looks like this:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "timestamp": "2026-03-10T12:00:00Z",
  "fieldErrors": { "password": "size must be between 8 and 100" }
}
```

---

## Configuration

Everything comes from environment variables. The defaults in `application.yml` are for **local development only**.

| Variable | Default | Notes |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/taskmanager` | |
| `SPRING_DATASOURCE_USERNAME` | `taskmanager` | |
| `SPRING_DATASOURCE_PASSWORD` | `taskmanager` | |
| `APP_JWT_SECRET` | a dev-only key | Base64, at least 256 bits. **Always set it outside dev:** `openssl rand -base64 32`. The app refuses to start with a shorter key. |
| `APP_JWT_EXPIRATION_MINUTES` | `60` | |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma separated |
| `APP_TIMEZONE` | `UTC` | Zone that defines "today" for overdue |
| `SPRING_PROFILES_ACTIVE` | | Set it to `json` for structured JSON logs (NFR-4) |

---

## Run it

You need either Java 21 or Docker. Every Maven command below also works through `./mvnw`, which downloads Maven for you.

### Option A: the whole stack with Docker Compose (recommended)

From `capstone/`:

```bash
cp .env.example .env
docker compose up --build
curl http://localhost:8080/actuator/health      # {"status":"UP",...}
```

Compose builds `./backend` (service `backend`) and starts PostgreSQL (service `db`). It passes the variables above to the backend.

### Option B: the backend on your machine, Postgres in Docker

```bash
docker run -d --name taskmanager-db -p 5432:5432 \
  -e POSTGRES_DB=taskmanager -e POSTGRES_USER=taskmanager -e POSTGRES_PASSWORD=taskmanager \
  postgres:16-alpine

cd capstone/backend
./mvnw spring-boot:run
```

### Option C: only the backend image

```bash
docker build -t taskmanager-backend ./backend
docker run --rm -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/taskmanager \
  -e APP_JWT_SECRET="$(openssl rand -base64 32)" \
  taskmanager-backend
```

The image is a multi-stage build: Maven compiles in the first stage, and the runtime stage is `eclipse-temurin:21-jre` with Spring Boot's layered jar, running as a non-root `app` user on port 8080.

### Try the API

```bash
TOKEN=$(curl -s localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"correct-horse"}' | jq -r .token)

curl -s localhost:8080/api/tasks -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"Read chapter 11","dueDate":"2026-01-31"}' -i

curl -s "localhost:8080/api/tasks?status=TODO&sort=dueDate,asc" -H "Authorization: Bearer $TOKEN" | jq
curl -s localhost:8080/api/tasks/summary -H "Authorization: Bearer $TOKEN" | jq
```

---

## Test it

```bash
./mvnw -B verify                         # all tests, then the JaCoCo report and the 70% line-coverage gate
./mvnw -B verify -DexcludedGroups=docker # skip the Testcontainers tests (no Docker available)
./mvnw -B test -Dtest=TaskServiceTest    # one class
open target/site/jacoco/index.html       # coverage report
```

No Java 21 installed? Run the build inside a container:

```bash
docker run --rm -v "$PWD":/app -w /app -v "$HOME/.m2":/root/.m2 \
  -v /var/run/docker.sock:/var/run/docker.sock \
  maven:3.9-eclipse-temurin-21 mvn -B verify
```

Mounting the Docker socket lets Testcontainers start PostgreSQL next to the build container. Leave that line out and add `-DexcludedGroups=docker` if you don't want that.

| Layer | Test | Kind | Docker? |
|---|---|---|---|
| Domain | `TaskTest` | plain JUnit: the overdue rule and the default status | no |
| Service | `TaskServiceTest`, `AuthServiceTest`, `TaskSortTest` | Mockito unit tests, including ownership and time zones | no |
| Security | `JwtServiceTest` | expiry, tampering, wrong key, short secret | no |
| Web | `TaskControllerTest`, `AuthControllerTest` | `@WebMvcTest` with the **real** security chain: 401 without or with a bad token, 404 for another user's task, 400 `fieldErrors`, CORS | no |
| Repository | `TaskRepositoryIT` | `@DataJpaTest` on PostgreSQL 16 with Flyway: scoping, sort with nulls last, aggregates, indexes | **yes** |
| Performance | `TaskListQueryCountIT` | listing tasks costs exactly one SQL statement (an N+1 guard) | **yes** |
| End to end | `TaskApiIT` | `@SpringBootTest` with MockMvc and PostgreSQL: the whole user journey and cross-user 404s | **yes** |

Tests that need Docker are tagged `@Tag("docker")`. They also use `@Testcontainers(disabledWithoutDocker = true)`, so they are **skipped** rather than failing when no Docker daemon is reachable. CI should run them.

> **Docker Engine 25 or newer:** older Testcontainers versions fail with `client version 1.32 is too old`. The `pom.xml` pins a newer Testcontainers release for that reason.

---

## Chapter links

| Code | Book concept |
|---|---|
| `task/controller` → `task/service` → `task/repository`, plus DTOs in `task/dto` | **Ch 11, layered / N-tier architecture**: presentation, business and data layers with one-way dependencies, and DTOs at the boundary |
| `TaskServiceTest`, `TaskSortTest`, `JwtServiceTest` (plain Mockito, no Spring context) | **Ch 2, unit tests that run in parallel**: fast, isolated and deterministic (the fixed `Clock`), written alongside the code |
| `security/` (`SecurityConfig`, `JwtAuthenticationFilter`, BCrypt, CORS), FR-6 404s, the short-secret check | **Ch 12, security**: authentication versus authorization, stateless tokens, least information on errors, secrets from the environment |
| `jacoco-maven-plugin` with a `check` rule (`jacoco.line.minimum` = 0.70) | **Ch 9, quality gates and code coverage** with JaCoCo |
| `GlobalExceptionHandler`, `ErrorResponse` | Ch 1, "exception handling" in the backend prompt, with one error contract (NFR-2) |
| `V1__init.sql`, `ddl-auto: validate` | Ch 1 SDD: the data model in the spec is the source of truth |
| `../debug-labs/` | Ch 1, "Iterative Improvement" and the bug-fix prompt: debugging with an agent |

---

## Exercises for the reader

Each exercise starts with a **spec change**. Update `../specs/01-product-spec.md` and `../specs/02-openapi.yaml` first, then ask your agent to implement against them (Chapter 1, SDD).

### 1. Refresh tokens

Short-lived access tokens with a long-lived, rotating refresh token.

**Acceptance criteria**
- Login and register return `refreshToken` and `refreshExpiresIn` (for example 14 days) in addition to the access token.
- `POST /api/auth/refresh` with a valid refresh token returns a new access token and a **new** refresh token. The old refresh token stops working (rotation).
- Reusing a rotated refresh token returns 401 and revokes every refresh token of that user (reuse detection).
- `POST /api/auth/logout` revokes the presented refresh token and returns 204.
- Refresh tokens are stored **hashed** (SHA-256) in a new table created by `V2__refresh_tokens.sql`, never in plain text.
- Tests cover rotation, expiry, reuse detection and logout. Coverage stays at 70% or more.

**Suggested agent prompt**
```
Context: Spring Boot 3.3 backend in capstone/backend (layered: controller/service/repository, JWT via jjwt,
Flyway). The spec now defines refresh tokens (see specs/01-product-spec.md and 02-openapi.yaml, section ...).

Task: Implement refresh tokens with rotation and reuse detection.
- Add V2__refresh_tokens.sql (id, user_id FK, token_hash, expires_at, revoked_at, created_at, index on token_hash).
- Add a RefreshTokenService in auth/, store only SHA-256 hashes, and rotate on every use.
- Add POST /api/auth/refresh and POST /api/auth/logout. Keep the ErrorResponse shape for errors.
- Write unit tests (Mockito) and one Testcontainers test for the full flow.
Do not change existing endpoints except to add fields to AuthResponse. First explain your plan and the
security trade-offs. Do not edit files until I agree.
```

### 2. Pagination

`GET /api/tasks` returns a page instead of the full list (needed for NFR-6 at scale).

**Acceptance criteria**
- `GET /api/tasks?page=0&size=20&status=TODO&sort=dueDate,asc` returns `{ content: Task[], page, size, totalElements, totalPages }`.
- `size` defaults to 20 and is capped at 100. A negative `page` or a `size` outside 1–100 returns 400 in the error shape.
- Filtering, sorting and the ownership scope behave exactly as before.
- The frontend is updated in the same change, or the old array response stays available under a versioned path. Record the decision in an ADR.
- `TaskListQueryCountIT` is updated: one page costs at most two statements (the page and the count).

**Suggested agent prompt**
```
Context: capstone/backend, TaskController/TaskService/TaskRepository. The spec now says GET /api/tasks is
paginated (see the updated 02-openapi.yaml schema TaskPage).

Task: Add pagination using Spring Data's Pageable, but keep our own validation of the sort parameter (TaskSort)
and cap size at 100. Return a TaskPage record, not Spring's Page, so the JSON matches the spec exactly.
Update the controller, service, repository and tests (MockMvc for the 400 cases, Testcontainers for the
query count). List every place the response shape changes so I can update the frontend.
```

### 3. Email reminders for tasks due within 7 days

**Acceptance criteria**
- A scheduled job (`@Scheduled`, cron configurable through `APP_REMINDERS_CRON`, default daily at 08:00 in `APP_TIMEZONE`) finds tasks that are not `DONE` and are due within the next 7 days, including today.
- Each user gets **one** digest email that lists their tasks. A user with no such tasks gets nothing.
- A task is not reminded twice for the same due date. Record it in a `task_reminders` table (`V3__task_reminders.sql`).
- Sending goes through an interface (`ReminderSender`), with an SMTP implementation (`spring-boot-starter-mail`) and a logging implementation for local dev. Tests use a fake.
- The job is safe to run on several instances (use a `SELECT ... FOR UPDATE SKIP LOCKED` or ShedLock approach, and explain the choice in an ADR).
- The spec gains an email field for users, or a documented alternative. Make that spec change first.

**Suggested agent prompt**
```
Context: capstone/backend. Tasks have due_date and status. "Today" comes from the injected Clock in
APP_TIMEZONE. We need daily reminder digests (see the new FR-8 in the spec).

Task: Design and implement the reminder job.
1. First propose the design: the query, idempotency (task_reminders table), multi-instance safety and the
   sender abstraction. Wait for my approval.
2. Then implement it with a Flyway migration, a ReminderService with a fixed-Clock unit test for the
   "within 7 days" boundary (6, 7 and 8 days ahead, and today), and a Testcontainers test for idempotency.
Explain any edge cases around time zones and daylight saving time.
```

### 4. Audit log

**Acceptance criteria**
- Every create, update and delete of a task writes an audit record: `who` (user id), `action` (CREATED, UPDATED or DELETED), `taskId`, `at` (timestamp) and `changes` (JSONB with the old and new values of the changed fields).
- The audit write happens in the **same transaction** as the change. If either fails, both roll back.
- `GET /api/tasks/{id}/history` returns the audit entries of one of **my** tasks, newest first. Another user's task returns 404.
- Audit rows are append-only: there is no update or delete endpoint, and the repository exposes no delete method.
- `V4__audit_log.sql` adds the table with an index on `(task_id, at)`.

**Suggested agent prompt**
```
Context: capstone/backend, a layered Spring Boot app. TaskService performs create/update/delete inside
@Transactional methods. The spec now includes FR-9 (audit log) and GET /api/tasks/{id}/history.

Task: Implement the audit log. Compare two approaches first, explicit calls from TaskService versus JPA
entity listeners or Hibernate Envers, and recommend one for this codebase with reasons. After I agree,
implement it with a migration, entity, repository, service changes, the history endpoint (scoped by
owner, 404 otherwise) and tests, including a test proving that the audit row and the task change roll
back together.
```

---

## Debug labs

[`../debug-labs/`](../debug-labs/) has "break it, then fix it with an agent" exercises. They are patches that introduce realistic bugs into this code: a miswired JWT filter, an N+1 query, an ownership leak and a time-zone off-by-one.
