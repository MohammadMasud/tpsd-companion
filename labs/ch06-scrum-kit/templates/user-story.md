# User story: <short title>

> Book: Chapter 6, "Scrum Artifacts > User Story" and "Definition of Ready". A user story says **what** to
> build, never **how**. It is the contract between the Product Owner and the Developers, and its
> acceptance criteria control the outcome. If it does not fit in one sprint, split it.

| Field | Value |
|---|---|
| ID | US-__ |
| Epic | |
| Source requirement | FR-__ / NFR-__ (see `capstone/specs/01-product-spec.md`) |
| Priority (rank in the product backlog) | |
| Size (story points, Fibonacci) | 1 / 2 / 3 / 5 / 8 / 13 |
| Product Owner | |

## Story

**As a** <type of user>
**I want** <some goal>
**so that** <some reason / value>

## Acceptance criteria

Write each criterion so a tester can run it. Given / When / Then works well.

1. **Given** <context> **when** <action> **then** <observable result>.
2. **Given** ... **when** ... **then** ...
3. Error case: **given** ... **when** ... **then** the API answers `4xx` with the standard error JSON.

## INVEST check (fill in before grooming ends)

| Letter | Question | Yes / No | Notes |
|---|---|---|---|
| **I**ndependent | Can it be built and released without waiting for another story? | | |
| **N**egotiable | Does it leave the "how" to the team, so details can still be discussed? | | |
| **V**aluable | Would a user or the business notice it if it shipped alone? | | |
| **E**stimable | Does the team understand it well enough to size it? | | |
| **S**mall | Does it fit comfortably in one sprint (ideally a few days)? | | |
| **T**estable | Can every acceptance criterion be verified? | | |

Any "No" means the story is not ready. Rewrite or split it, then check again.

## Notes and conversation

- Open questions for the PO:
- Out of scope:
- Links (designs, API contract `capstone/specs/02-openapi.yaml`):

---

### Worked example (capstone)

**US-11: See overdue tasks highlighted on the dashboard** (FR-7, 3 points)

As a user, I want overdue tasks highlighted on my dashboard so that I notice deadlines I have missed.

1. Given a task with a due date before today and status `TODO`, when I open the dashboard, then the task is highlighted as overdue.
2. Given a task with a due date before today and status `DONE`, when I open the dashboard, then it is **not** highlighted.
3. Given a task due today, when I open the dashboard, then it is not overdue.
4. Given I have no overdue tasks, when I open the dashboard, then no highlight appears and the overdue count is 0.
