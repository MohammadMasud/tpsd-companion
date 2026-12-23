# Phase 0: Specification (SDD)

**Agent:** `spec-analyst` · **Skill:** `story-to-acceptance-criteria` · **Output:** `specs/01-product-spec.md`, `specs/02-openapi.yaml` · **Tag:** `phase-0-spec`

> Source: Ch 1 (Phase 1), "Start with a Product Specification" (the Product Specification Agent prompt, written there for an Internship Tracker), and the SDD "Specification prompt". Adapted here to the Task Manager.
> *"A common beginner mistake is to jump directly into code generation. That is usually where weak results begin."*

This repo already contains the finished spec. To practice, move it aside (`mv specs specs.reference`), generate your own, and then compare the two.

## Prompt from the book (adapted)
```
You are a senior product analyst and software architect.
Create a detailed software specification for a Task Manager web application.

Business goal:
Give individuals one secure place to track their tasks.

Core features:
- User registration and login
- Create, edit, delete tasks
- Fields: title, description, status (TODO, IN_PROGRESS, DONE), dueDate
- Filter by status, sort by due date
- Dashboard showing counts by status and overdue tasks

Technical stack:
- Frontend: React with TypeScript
- Backend: Spring Boot with Java 21
- Database: PostgreSQL
- Deployment: AWS
- Authentication: JWT

Produce:
1. Functional requirements
2. Non-functional requirements
3. User stories
4. Acceptance criteria
5. Data model
6. REST API contract
7. Suggested folder structure
8. Deployment overview

Write clearly and professionally as if this will guide implementation.
```

## Stronger version
```
Role: senior product analyst + software architect. You write specs that AI agents implement without guessing.

Context: a portfolio-grade Task Manager (individual users, private tasks). The spec will be the single
source of truth for backend, frontend, QA and DevOps agents.

Produce TWO files:
A) specs/01-product-spec.md with numbered sections:
   1 Business goal · 2 Users/roles · 3 Functional requirements as a table with IDs FR-1..n
   4 Non-functional requirements NFR-1..n (security, error format, quality/coverage %, operability, portability, performance with a number)
   5 User stories US-1..n, each with Given/When/Then acceptance criteria including at least one negative case
   6 Data model (tables, columns, types, constraints, indexes; Flyway V1__init.sql)
   7 Pointer to the OpenAPI file · 8 Technical stack with versions · 9 Out of scope for v1
B) specs/02-openapi.yaml (OpenAPI 3.0.3) covering every endpoint, request/response schema, status code, bearer auth,
   and one shared ErrorResponse schema {status, error, message, path, timestamp, fieldErrors?}.

Constraints / decisions already made:
- Validation limits: username 3–50, password 8–100, title 1–120, description ≤ 2000.
- A user must never see another user's task; respond 404 (not 403) so existence is not revealed.
- Overdue = dueDate < today AND status != DONE.
- No refresh tokens, sharing or email reminders in v1 (list them as out of scope).

Output rules: every requirement must be testable (a number, a status code, or an observable result).
End with "Open questions" and "Assumptions". Do not write any code.
```

## What to check in the output
- [ ] Every FR and NFR has an ID, and every one is **testable**. "Fast" is not testable. "p95 < 300 ms for 1,000 tasks" is.
- [ ] Each user story has acceptance criteria that include negative paths (400, 401, 404, 409).
- [ ] The ownership rule (404 for another user's task) is stated explicitly.
- [ ] The data model has foreign keys, `NOT NULL` constraints, and indexes that support the list query.
- [ ] The OpenAPI file parses (`npx @redocly/cli lint specs/02-openapi.yaml`), and its names match the spec text.
- [ ] The out-of-scope section exists. Without it, agents gold-plate.
- [ ] Compare it with `specs.reference/`. Note what your version missed or added in `docs/retro.md`.

```bash
git add specs && git commit -m "Phase 0: product spec + OpenAPI contract" && git tag phase-0-spec
```
