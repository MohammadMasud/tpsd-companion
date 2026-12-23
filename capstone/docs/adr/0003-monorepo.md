# ADR 0003: Monorepo for spec, backend, frontend, infra and agent configuration

- **Status:** Accepted
- **Date:** 2026-12
- **Book:** Ch 1 ("Setting Up Agentic Development": open the agent at the project root so it can see README, build files and source structure), Ch 4 (Git workflow)

## Context
In SDD, the spec, the API contract, both applications, the tests, the infrastructure and the agent instructions change **together**. A feature like "add task priority" touches `specs/`, a Flyway migration, backend DTOs, frontend types, tests and maybe docs. AI agents work best when all of that context is visible from one root, and when one `AGENTS.md` governs everything.

## Decision
Keep everything for the capstone in one repository, under `capstone/`:
`specs/` (the source of truth), `backend/`, `frontend/`, `infra/terraform/`, `docs/`, `prompts/`, `agents/` and `.claude/` (agent and skill config), with `AGENTS.md` and `CLAUDE.md` at the capstone root. CI uses **path filters** (`capstone/**`) and per-job `working-directory` so the rest of the repo (the labs) doesn't trigger capstone builds.

## Consequences
- ✅ One pull request can change the spec, contract, backend and frontend atomically, and one review covers it all.
- ✅ Agents see the whole system. Traceability from a requirement to code and tests stays within one tree.
- ✅ The git tags per phase (`phase-0-spec` … `phase-9-review`) snapshot the whole system at each step.
- ⚠️ CI needs path filters and working directories (this is handled in `capstone-ci.yml`).
- ⚠️ The backend and frontend are versioned and released together. That is fine for one team and one deployable.

## Alternatives considered
- **Separate repos for the API, the web app and infra:** independent release cycles, but contract changes need coordinated PRs across repos, and agents lose cross-cutting context. Better suited to multiple teams (Conway's Law, Ch 17).
- **Git submodules:** combine the downsides of both approaches. Rejected.
