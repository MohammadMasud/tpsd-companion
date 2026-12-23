# Phase 5: Tests

**Agent:** `qa-engineer` · **Skills:** `write-unit-tests`, `story-to-acceptance-criteria` · **Tag:** `phase-5-tests`

> Source: Ch 1, Step 5 "Testing the System" (the backend and frontend test prompts), the Phase 2 "QA Agent" prompt, and the SDD "Testing prompt" ("Generate test cases based on the acceptance criteria defined earlier"). Adapted: Jest → **Vitest** (it has the same API and is Vite-native).

## Prompts from the book (adapted)

### Backend
```
Generate unit and integration tests for the Spring Boot application.

Include:
- Controller tests
- Service tests
- Repository tests
- MockMvc usage
- Testcontainers for PostgreSQL

Ensure good coverage.
```

### Frontend
```
Generate tests for React components using:
- Vitest
- React Testing Library

Cover:
- Login flow
- Task creation
- API mocking
```

### QA Agent (Phase 2)
```
You are a QA automation engineer.
Based on the Task Manager application spec, generate:
- backend unit tests
- backend integration tests
- frontend component tests
- API test scenarios
- test data setup plan
Use: JUnit 5, MockMvc, Mockito, React Testing Library, Vitest.
Also provide a concise test strategy covering functional, validation, and security cases.
```

## Stronger version
```
Act as agents/qa-engineer.md and use the write-unit-tests skill.
Source of truth: acceptance criteria in specs/01-product-spec.md §5 (US-1..US-6) and specs/02-openapi.yaml.
Derive tests from the acceptance criteria, NOT from the implementation.

1. First output a traceability table: AC → test level → test name. Mark gaps. Wait for my OK.
2. Backend:
   - Service unit tests (Mockito): default status TODO, ownership → NotFound, overdue boundary (due today is NOT overdue;
     DONE is never overdue) using a fixed Clock, sort allow-list rejects unknown fields.
   - @WebMvcTest/MockMvc: 201 + Location, 400 + fieldErrors.title, 401 JSON without token, 404 shape.
   - @SpringBootTest + Testcontainers postgres:16-alpine: Flyway applies; user B gets 404 on user A's task;
     GET ?status=TODO&sort=dueDate,asc returns only TODO in order; summary counts; JWT expired/tampered → 401.
3. Frontend (Vitest + RTL, mock services/*): login success navigates to dashboard, login failure shows message,
   task form validation, filter change calls taskService.list with {status:'TODO'}, dashboard renders summary counts.
4. Run `mvn -B verify` (JaCoCo ≥ 70% line) and `npm test -- --run`. Paste totals and coverage.
Rules: never change production code to make a test pass — report the defect instead. No assertion-free tests.
```

## What to check in the output
- [ ] Every acceptance criterion maps to at least one test (check the traceability table).
- [ ] Mutation sanity check: break one rule by hand (for example, remove the `userId` filter). At least one test **must** fail.
- [ ] The time-dependent tests use an injected `Clock`. Nothing flaky depends on `LocalDate.now()`.
- [ ] The integration tests use Testcontainers, not H2, so they behave exactly like Postgres in production.
- [ ] Coverage is ≥ 70%, but read the report: are the *important* branches (auth, ownership) covered?
- [ ] Frontend tests query by role or label, not by CSS class or test-id where a role exists.

```bash
git add . && git commit -m "Phase 5: acceptance-criteria tests" && git tag phase-5-tests
```
