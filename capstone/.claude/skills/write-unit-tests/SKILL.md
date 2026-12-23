---
name: write-unit-tests
description: Generate and improve tests for this project, backend (JUnit 5, Mockito, MockMvc, Testcontainers) or frontend (Vitest + React Testing Library), derived from acceptance criteria, then run them and report coverage. Use when asked to create, improve, or review tests, or after any bug fix (regression test).
---

# Skill: write tests

> Book: Ch 1, "Setting Up Codex": the `junit-test-writer` skill example ("Inspect the target class. Identify business rules, validation rules, and edge cases..."). Step 5, "Testing the System". See also Ch 2 (TDD) and Ch 8 (quality strategies).

## Steps
1. **Inspect the target.** Read the class or component and the acceptance criteria it implements (`specs/01-product-spec.md` §5).
2. **List the cases before writing code:** happy path, validation rules, business rules (ownership, overdue, default status, sorting), boundaries, and error paths.
3. **Pick the right level.**
   | Level | Tooling | Use for |
   |---|---|---|
   | Unit (service) | JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`) | business rules, mapping, overdue logic (inject a `Clock`) |
   | Web slice | `@WebMvcTest` + MockMvc (+ `@WithMockUser` or a real JWT) | status codes, JSON shape, validation → 400 `fieldErrors`, 401 |
   | Integration | `@SpringBootTest` + Testcontainers `postgres:16-alpine` | Flyway, repository queries, ownership 404, end-to-end auth |
   | Frontend component | Vitest + React Testing Library + `@testing-library/user-event` | forms, the login flow, list filter and sort, dashboard counts; mock `services/` |
4. **Write the tests.**
   - Name them `methodOrBehavior_condition_expectedResult` and add `@DisplayName("US-3 AC2: missing title returns 400")`.
   - Use Arrange / Act / Assert, one behavior per test, and assert on **business outcomes** (status, fields), not on internals.
   - Don't test private methods directly. Don't mock the class under test.
   - Frontend: query with `getByRole` or `getByLabelText`, use `await userEvent...`, and `vi.mock('../services/taskService')`.
5. **Run them.** Backend: `cd backend && mvn -B verify` (JaCoCo report at `target/site/jacoco/index.html`). Frontend: `cd frontend && npm test -- --run`.
6. **For a bug fix**, write the failing regression test *first*, check that it fails, then fix the bug.
7. **Summarize** what was tested, the coverage before and after, and what still needs manual review.

## Output format
```markdown
### Tests for <Class/Component>
| Case | Level | Test name | AC |
|---|---|---|---|
**Files:** ...
**Run:** `mvn -B verify` → Tests: X passed · Line coverage: Y% (was Z%)
**Not covered / needs human review:** ...
```
