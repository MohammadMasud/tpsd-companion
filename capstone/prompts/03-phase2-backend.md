# Phase 2: Backend

**Agent:** `backend-dev` · **Skills:** `design-rest-endpoint`, `write-flyway-migration`, `write-unit-tests` · **Output:** `backend/` · **Tag:** `phase-2-backend`

> Source: Ch 1, Step 2 "Backend Code Generation" (Spring Boot backend prompt) and Phase 2 "Backend Agent". Adapted: Java 17 → **Java 21**, and the entities and endpoints now come from this spec.

## Prompt from the book (adapted)
```
Generate a Spring Boot application for the task management system.

Requirements:
- Java 21
- Spring Boot 3.3 (Web, Security, Data JPA, Validation, Actuator)
- Spring Data JPA
- PostgreSQL
- JWT authentication

Entities:
- User (id, username, password)
- Task (id, title, description, status, dueDate, userId)

Include:
- REST controllers
- Service layer
- Repository layer
- JWT authentication filter
- BCrypt password encoding
- Exception handling
- application.yml configuration
- Flyway migration scripts

Ensure production-quality code and best practices.
```

## Stronger version
Run it as **two prompts**: plan first, then implement. That is the Claude Code "reasoning before action" style from Ch 1.

**2a: Plan**
```
Act as agents/backend-dev.md. Read AGENTS.md, specs/01-product-spec.md and specs/02-openapi.yaml.
Analyze first. Do not create files yet.
Give me: the package structure, the list of classes with one-line responsibilities, the Flyway V1 SQL,
the security filter chain (which paths are public), and how ownership (FR-6 → 404) and overdue (FR-7) are implemented.
List assumptions and questions.
```
**2b: Implement**
```
Implement the plan in capstone/backend as a Maven project (Java 21, Spring Boot 3.3.x).

Contract (binding): specs/02-openapi.yaml — exact paths, status codes, JSON field names, ErrorResponse shape.
Must-haves:
- Entities User, Task (+ TaskStatus enum) mapped to Flyway V1__init.sql exactly as spec §6; ddl-auto=validate.
- DTO records: RegisterRequest, LoginRequest, AuthResponse, TaskRequest, TaskResponse(Task), TaskSummary, ErrorResponse.
- Bean Validation limits from the spec; one @RestControllerAdvice → NFR-2 shape with fieldErrors on 400.
- Security: stateless, CSRF off (bearer tokens only), BCrypt, JWT filter (jjwt, HS256, key = base64 APP_JWT_SECRET ≥ 256 bits,
  expiry APP_JWT_EXPIRATION_MINUTES default 60), public: /api/auth/**, /actuator/health; everything else authenticated.
  Unauthenticated → 401 JSON (custom AuthenticationEntryPoint), not 403.
- CORS from APP_CORS_ALLOWED_ORIGINS (comma-separated).
- Tasks always queried by (id, userId); not found or not owned → 404.
- POST returns 201 + Location /api/tasks/{id}; DELETE 204; list supports status filter and sort allow-list
  (dueDate|createdAt, asc|desc, default createdAt,desc); /summary returns {todo, inProgress, done, overdue}.
- overdue computed with an injectable java.time.Clock.
- Config only from env: SPRING_DATASOURCE_URL/USERNAME/PASSWORD, APP_JWT_SECRET, APP_JWT_EXPIRATION_MINUTES, APP_CORS_ALLOWED_ORIGINS.
- JaCoCo plugin enforcing ≥ 70% line coverage on `mvn verify`.
- Multi-stage Dockerfile exposing 8080 (Phase 6 will review it).
Verification: run `mvn -B verify` and paste the summary. Do not stop at "it compiles".
```

## What to check in the output
- [ ] `mvn -B verify` passes **on your machine**. Don't accept "should work".
- [ ] `curl` the flow by hand: register → login → create → list → another user gets 404 for your task.
- [ ] An unauthenticated `GET /api/tasks` returns **401 with the JSON error shape**, not a 403 or an HTML page.
- [ ] Sending `sort=title;drop table` returns 400. The sort field is allow-listed.
- [ ] No entity is returned from a controller, and `password_hash` never appears in any response.
- [ ] Secrets come only from the environment. `grep -rn "secret" backend/src/main/resources` should show placeholders only.
- [ ] The migration matches spec §6 exactly (types, the cascade, both indexes).
- [ ] Compare with the reference `backend/` in this repo. Where your agent's version differs, decide which is better and why.

```bash
git add backend && git commit -m "Phase 2: Spring Boot backend from spec" && git tag phase-2-backend
```
