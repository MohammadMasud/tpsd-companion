---
name: story-to-acceptance-criteria
description: Convert a feature request or user story into an INVEST-checked user story with testable Given/When/Then acceptance criteria, requirement IDs and test ideas, aligned with capstone/specs. Use when a story is vague, when adding a feature to the spec, or before writing tests.
---

# Skill: user story → acceptance criteria

> Book: Ch 1, "Agents and Skills": *Converting user stories into acceptance criteria*. SDD step: "Break it into user stories and acceptance criteria". See also Ch 5–6 (Definition of Ready) and `labs/ch06-scrum-kit/`.

## Steps
1. **Read the context.** Read `specs/01-product-spec.md` (existing FR, NFR and US IDs) and `specs/02-openapi.yaml`.
2. **Restate the story** as `As a <role>, I want <capability> so that <benefit>`. The role must exist in §2 of the spec (currently only *User*).
3. **INVEST check.** Is it Independent, Negotiable, Valuable, Estimable, Small and Testable? If it is too big, split it by workflow step, by business rule or by happy path versus edge case, and repeat the steps for each part.
4. **Write the acceptance criteria** in Given/When/Then form, with observable results (HTTP status, response field, UI text). Always include:
   - the happy path
   - at least one **validation** failure (400 with `fieldErrors.<field>`)
   - **auth** (401 with no token) and **ownership** (404 for another user's resource, FR-6) where relevant
   - **boundaries** (min and max length, empty list, null optional fields, the date "today")
5. **Map the criteria to requirements.** Link each criterion to the FR or NFR IDs it covers. Add new FR rows using the next free ID.
6. **Note the API and data impact.** List the new or changed endpoints and schemas, and say whether a Flyway migration is needed.
7. **List test ideas.** For each criterion, name the test level that proves it (unit, MockMvc, Testcontainers or component).
8. **List open questions** along with the default you assume for each.

## Output format
```markdown
### US-<n> <Title>
*As a <role>, I want <capability> so that <benefit>.*
**Requirements:** FR-x, NFR-y   **INVEST:** ✅ (or notes on the split)

| # | Given | When | Then |
|---|---|---|---|
| AC1 | ... | ... | ... |

**API / data impact:** ...
**Test ideas:** AC1 → MockMvc `create_returns201AndLocation`; AC2 → ...
**Open questions:** 1. ... (assumed: ...)
```

## Example (from this spec)
US-3 Create a task. AC1: *Given* I am logged in, *When* I POST `/api/tasks` with `{"title":"Write ADR"}`, *Then* I get 201, `status` is `TODO`, and `Location` is `/api/tasks/{id}`. AC2: *Given* the body has no title, *When* I POST it, *Then* I get 400 with `fieldErrors.title`.
