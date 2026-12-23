# CLAUDE.md

@AGENTS.md

The project rules, commands, conventions and Definition of Done are in [`AGENTS.md`](AGENTS.md), which is imported above. Read it first. This file only adds what is specific to Claude Code.

## Working style for Claude Code
- **Analyze before acting.** For any non-trivial request, first explain the relevant architecture, risks and a step-by-step plan, and do not edit files yet. Implement after the plan is agreed (Book Ch 1: "Analyze this codebase first. Do not change files yet...").
- Use **plan mode** for multi-file features. Make small, reviewable steps, and run the relevant command from AGENTS.md §3 after each step.
- When a change touches both backend and frontend, start with the contract (`specs/02-openapi.yaml`), then the backend, then the frontend.

## Subagents (`.claude/agents/`)
Delegate focused work so the main conversation stays clean:

| Subagent | Use it for |
|---|---|
| `spec-analyst` | Turning a vague request into spec changes, user stories and acceptance criteria |
| `architect` | Design, boundaries, ADRs, and the impact analysis before a change |
| `backend-dev` | Spring Boot implementation that follows the spec |
| `frontend-dev` | React and TypeScript implementation that follows the spec |
| `qa-engineer` | The test strategy, plus unit, integration and component tests and coverage gaps |
| `devops-engineer` | Docker, Compose, GitHub Actions and Terraform |
| `security-reviewer` | Read-only security review of auth, input handling, secrets and infra |
| `code-reviewer` | Read-only final review against the spec and Definition of Done, with a prioritized fix list |

For example: *"Use the backend-dev subagent to implement US-6 (GET /api/tasks/summary), then the qa-engineer subagent to add tests, then the code-reviewer subagent."*

## Skills (`.claude/skills/`)
`story-to-acceptance-criteria`, `design-rest-endpoint`, `write-flyway-migration`, `write-unit-tests`, `dockerize-service`, `github-actions-pipeline`, `security-review-checklist` and `estimate-story`. Claude loads a skill when its description matches the task. You can also ask for one by name: *"Use the write-flyway-migration skill to add a priority column."*

## Prompts
The phase prompts for rebuilding the app from the spec are in [`prompts/`](prompts/). The phase-by-phase path is in [`README.md`](README.md#build-it-yourself-the-agentic-way).

## Guardrails
- Don't run `terraform apply`, push images or deploy anything. Those are human decisions.
- Don't edit `specs/` unless the task is explicitly a spec change.
- Don't disable tests, lower the coverage threshold or add `@Disabled` to get a green build.
