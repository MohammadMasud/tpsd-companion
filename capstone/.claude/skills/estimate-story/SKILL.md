---
name: estimate-story
description: Estimate a user story or feature for the Task Manager using relative story points plus a three-point (PERT) range, listing tasks, risks and assumptions; optionally cross-check with the Chapter 10 estimation calculators. Use during backlog refinement or sprint planning.
---

# Skill: estimate a story

> Book: Ch 10 (Estimation), and Ch 5–6 (Agile and Scrum). Calculators: [`labs/ch10-estimation/`](../../../../labs/ch10-estimation/) (from `capstone/` this is `../labs/ch10-estimation`), which covers COCOMO, Function Points, Use Case Points, story points and the cone of uncertainty.
>
> An AI estimate is a **starting point for the team's conversation**, never a commitment. The team owns the number.

## Steps
1. **Check readiness (Definition of Ready).** The story has acceptance criteria (if not, run `story-to-acceptance-criteria` first), its dependencies are known, and it is small enough for one sprint.
2. **Break it into tasks** across the layers: spec/OpenAPI, migration, backend (controller, service, repository), frontend (service, component, page), tests (unit, integration, component), docs and CI. Put an hours range on each task.
3. **Find the risks and unknowns:** new technology, security-sensitive code, data migration, cross-team dependencies. Each one widens the range.
4. **Do a three-point estimate** of the total effort: optimistic **O**, most likely **M** and pessimistic **P**.
   `PERT = (O + 4M + P) / 6`, `σ = (P − O) / 6`. Report PERT ± σ.
5. **Assign relative story points** on the Fibonacci scale (1, 2, 3, 5, 8, 13) by comparing with reference stories:
   - **2 pts**: US-6 dashboard summary (one query and one endpoint, plus a small UI card)
   - **5 pts**: US-4 list with filter and sort (validation, allow-listing, indexes, UI controls, tests)
   - **8 pts**: US-1 and US-2 registration and login with JWT (security config, filter, error handling, frontend auth flow)
   - Anything above 8 should be split.
6. **Cross-check (optional).** Use the Ch 10 lab tools, for example the story-point or Function Point calculator in `labs/ch10-estimation/`, and note any big disagreement.
7. **Place it on the cone of uncertainty.** If the spec is still changing, say so and give a wider range.

## Output format
```markdown
### Estimate: US-<n> <title>
**Story points:** 5 (compared to US-4)   **PERT:** 14 h ± 2.3 h  (O 9 / M 13 / P 23)
| Task | Layer | Hours (range) |
|---|---|---|
**Risks / unknowns:** ...   **Assumptions:** ...
**Cross-check (Ch 10 lab):** ...   **Confidence:** low / medium / high
**Suggested split (if > 8):** ...
```
