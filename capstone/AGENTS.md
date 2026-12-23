# AGENTS.md: instructions for any coding agent working in `capstone/`

> This file is tool-neutral. Codex, Claude Code, GitHub Copilot, Cursor, Gemini CLI and similar agents can all read it.
> Book: Chapter 1, "Setting Up Agentic Development" ("Project instruction... through files such as AGENTS.md").
> Claude Code users: see also [`CLAUDE.md`](CLAUDE.md). For role prompts, see [`agents/`](agents/) and [`.claude/agents/`](.claude/agents/).

## 1. What this project is
**Task Manager** is a full-stack app built with Spec Driven Development (SDD):
- `backend/`: Java 21, Spring Boot 3.3 (Web, Security, Data JPA, Validation, Actuator), PostgreSQL 16, Flyway and jjwt.
- `frontend/`: React 18, TypeScript, Vite, React Router, Axios, Material UI, Vitest and React Testing Library.
- `docker-compose.yml`: db, backend and frontend. `infra/terraform/`: AWS (VPC, EC2, RDS, S3 with CloudFront). CI lives in `../.github/workflows/capstone-*.yml`.

## 2. The golden rule: the spec is the source of truth
1. Read [`specs/01-product-spec.md`](specs/01-product-spec.md) and [`specs/02-openapi.yaml`](specs/02-openapi.yaml) **before** writing code.
2. The OpenAPI file is the **binding contract**. Paths, status codes, field names and the error shape must match it exactly.
3. If a request conflicts with the spec, **stop and say so**. Propose a spec change first. Code follows the spec, never the reverse.
4. Trace your work. Mention the requirement IDs you implement or test (`FR-3`, `NFR-2`, `US-5`) in PR descriptions, and in test names or `@DisplayName` where it helps.
5. Do not invent features that are out of scope for v1 (sharing, refresh tokens, email reminders, extra roles) unless the spec has been updated.

## 3. Commands (run them; don't just suggest them)
| What | Command (from `capstone/`) |
|---|---|
| Backend build, test and coverage (JaCoCo) | `cd backend && mvn -B verify` (or `./mvnw -B verify` without a local Maven) |
| Backend run locally (requires a running Postgres) | `cd backend && mvn spring-boot:run` |
| Frontend install | `cd frontend && npm ci` |
| Frontend lint | `cd frontend && npm run lint` |
| Frontend tests (single run) | `cd frontend && npm test -- --run` |
| Frontend build | `cd frontend && npm run build` |
| Full stack | `cp .env.example .env && docker compose up --build` |
| Compose config check | `docker compose config --quiet` |
| Terraform check | `cd infra/terraform && terraform fmt -check && terraform init -backend=false && terraform validate` |

Testcontainers-based backend tests need a running Docker daemon.

## 4. Coding conventions
### Backend
- Base package `com.tpsd.taskmanager`, organized **by feature**: `auth/`, `task/` (`controller`, `service`, `repository`, `entity`, `dto`), `security/`, `config/` and `common/error/`. Follow the existing structure.
- Use a layered architecture: **controller → service → repository**. Keep controllers thin and put business rules in services.
- Use DTOs (Java records) at the API boundary. Never return JPA entities from controllers.
- Validate input with Jakarta Bean Validation on request DTOs, with limits taken from the spec (title 1–120, description ≤ 2000, username 3–50, password 8–100).
- Map every error through one `@RestControllerAdvice` to the NFR-2 shape `{status, error, message, path, timestamp, fieldErrors?}`.
- **Ownership:** every task query is scoped by the authenticated user's id. If a task belongs to someone else, answer **404**, not 403 (FR-6).
- Make schema changes only through **new** Flyway migrations (`V2__...sql`, and so on). Never edit a migration that has already been applied.
- Configuration comes from environment variables (`SPRING_DATASOURCE_*`, `APP_JWT_SECRET`, `APP_JWT_EXPIRATION_MINUTES`, `APP_CORS_ALLOWED_ORIGINS`). Never hard-code secrets.
- Write tests with JUnit 5, Mockito for unit tests, MockMvc for the web layer and Testcontainers for Postgres. Keep line coverage at 70% or more.

### Frontend
- Use strict TypeScript and no `any` without a comment that explains why.
- Make all HTTP calls through the service layer (`src/services/`, one Axios instance with a JWT interceptor). Components never call Axios directly.
- Keep components small. The layout is `components/`, `pages/`, `hooks/`, `services/`, `context/` (auth), `types/` (mirrors the OpenAPI schemas), `utils/`, and `test/` (MSW handlers and test setup).
- Every component that has behavior gets a Vitest and React Testing Library test, with the API mocked by MSW (`src/test/handlers.ts`). Query by role or label, not by CSS class.
- Use Material UI components. Forms validate on the client with the same limits as the spec, and the server is still the authority.

### General
- Make small, focused changes. **Don't change unrelated files** or reformat whole files.
- Explain your assumptions before making a major design change. Record significant decisions as an ADR in `docs/adr/`.
- Never commit `.env`, keys, tokens, `*.tfstate` or real AWS account IDs.
- Every bug fix comes with a regression test that fails before the fix.

## 5. Definition of Done (for any change an agent produces)
- [ ] It traces to a requirement or acceptance criterion in the spec, or the spec was updated first.
- [ ] It conforms to `specs/02-openapi.yaml`: paths, codes, field names and the error shape.
- [ ] `mvn -B verify` passes, and the JaCoCo line coverage is at least 70%.
- [ ] `npm run lint`, `npm test -- --run` and `npm run build` pass.
- [ ] There are new or updated tests for new behavior, including a negative or security case (401, 404 for another user's task, 400 validation).
- [ ] `docker compose up --build` still starts the stack, and `/actuator/health` reports `UP`.
- [ ] No secrets were added. The security review checklist (`.claude/skills/security-review-checklist/`) was considered for auth, input or config changes.
- [ ] The docs (README, ADR or prompts) are updated if behavior or setup changed.
- [ ] The summary states what was done, what was tested, and **what still needs a human to review**.

## 6. How to work (the Chapter 1 iteration cycle)
**Prompt → generate → validate (run it) → test → review.** First analyze and propose a plan. Then implement in small steps, run the commands above after each step, and finish with a self-review against the Definition of Done.
