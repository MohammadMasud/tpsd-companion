# Capstone: Task Manager (built the agentic way)

> Companion project for **Transitioning into Professional Software Development (AI Edition)**, Chapter 1: *"A Real Project Walkthrough: Task Management System"* and *"Becoming a Professional Developer Through Agentic Development."*

A production-style, full-stack **Task Manager**:

- **Backend:** Java 21, Spring Boot 3.3, Spring Security (stateless JWT), Spring Data JPA, PostgreSQL 16, Flyway
- **Frontend:** React 18, TypeScript, Vite, React Router, Axios, Material UI
- **Quality:** JUnit 5, Mockito, MockMvc, Testcontainers and JaCoCo (≥ 70%), plus Vitest and React Testing Library
- **DevOps:** Docker Compose, GitHub Actions CI, optional OIDC deploy, and Terraform for AWS (VPC, EC2, RDS, S3 with CloudFront, SSM)

The code isn't really the point. **The process is.** Everything here is driven by a written spec ([`specs/`](specs/)), and every piece was produced by a specialized AI agent ([`agents/`](agents/), [`.claude/agents/`](.claude/agents/)) using reusable skills ([`.claude/skills/`](.claude/skills/)), then validated, tested and reviewed by a human orchestrator. You can study the result, or rebuild it yourself, phase by phase, with your own agents.

> *"Define clearly. Prompt effectively. Iterate intelligently. Validate rigorously."* (Ch 1)

---

## Quickstart
Requirements: Docker with Docker Compose.
```bash
cd capstone
cp .env.example .env
docker compose up --build
```
| URL | What |
|---|---|
| http://localhost:5173 | The app (nginx serves the SPA and proxies `/api/` to the backend) |
| http://localhost:8080/actuator/health | Backend health, which should report `{"status":"UP"}` |
| `localhost:5432` | PostgreSQL (user, password and database are `taskmanager`, dev only) |

Register a user, create a few tasks with due dates, filter them by status, and look at the overdue counts on the dashboard.

Stop the stack with `docker compose down` (add `-v` to also delete the database volume).

### Without Docker (for development)
```bash
# Terminal 1: the database only
docker compose up db
# Terminal 2: the backend (Java 21)
cd backend && SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/taskmanager \
  SPRING_DATASOURCE_USERNAME=taskmanager SPRING_DATASOURCE_PASSWORD=taskmanager \
  APP_JWT_SECRET=$(openssl rand -base64 48) APP_CORS_ALLOWED_ORIGINS=http://localhost:5173 \
  ./mvnw spring-boot:run
# Terminal 3: the frontend (Node 20). The Vite dev server proxies /api to :8080
cd frontend && npm ci && npm run dev
```

### Run the checks
```bash
cd backend  && ./mvnw -B verify                                             # tests + JaCoCo, report in target/site/jacoco/
cd frontend && npm ci && npm run lint && npm test -- --run && npm run build
```

---

## Folder map
```
capstone/
├── specs/                   ← SOURCE OF TRUTH: product spec (FR/NFR/US) + OpenAPI contract
├── backend/                 Spring Boot API (Dockerfile, Flyway migrations, tests)
├── frontend/                React + TS SPA (Dockerfile with nginx, Vitest tests)
├── docker-compose.yml       db + backend + frontend for local use
├── .env.example             every environment variable, with dev-safe defaults
├── AGENTS.md                tool-neutral rules for ANY coding agent (Codex, Copilot, Cursor, Claude Code...)
├── CLAUDE.md                Claude Code specifics (imports AGENTS.md)
├── agents/                  tool-neutral agent role cards (paste into any tool)
├── .claude/
│   ├── agents/              Claude Code subagents (same roles as agents/)
│   └── skills/              reusable skills (SKILL.md): acceptance criteria, REST design, migrations, tests, Docker, CI, security, estimation
├── prompts/                 one prompt file per phase: the book's prompt, a stronger version, and what to check
├── docs/
│   ├── architecture.md      C4 context and container diagrams, auth sequence, ER model, AWS topology, risks
│   ├── adr/                 Architecture Decision Records (JWT, Flyway, monorepo, S3 with CloudFront)
│   └── sdd-walkthrough.md   the story of how the spec became code through agents and review
├── infra/terraform/         AWS IaC (VPC, EC2, RDS, S3 with CloudFront, SSM, ECR, OIDC). Never auto-applied
└── debug-labs/              broken scenarios to practice the debug → fix → regression-test loop
../.github/workflows/
├── capstone-ci.yml          CI: backend verify + JaCoCo, frontend lint/test/build, Docker build, compose + Terraform validate
└── capstone-deploy.yml      OPTIONAL manual deploy to AWS through OIDC (ECR, S3, CloudFront invalidation, SSM redeploy)
```

---

## Two ways to use this capstone
1. **Study the finished system.** Read the spec, then trace one requirement end to end. For example, **FR-6** ("another user's task returns 404") goes from the spec, to the OpenAPI file, to `TaskService` and `TaskRepository`, to the integration test, to the security review checklist.
2. **Rebuild it with your own agents (recommended).** Delete or rename `backend/` and `frontend/` (and optionally `docs/`, `infra/` and the workflows), then regenerate them **from the spec** by following the phases below. Afterwards, compare your result with the reference (`git diff phase-N-... -- backend/`, or a side-by-side tool). Where does your agent's version differ? Which is better, and why? That comparison is where most of the learning happens.

```bash
git switch -c my-agentic-build
git mv backend backend.reference && git mv frontend frontend.reference
git commit -m "Start agentic rebuild"
```
(Tell your agent to **ignore** the `*.reference` folders until the comparison step. Otherwise it will just copy them.)

---

## Build it yourself the agentic way
The Ch 1 iteration cycle repeats in every phase: **prompt → generate → validate (run it) → test → review.** At the end of each phase, commit and tag, so you can always diff and roll back.

| # | Phase | Agent | Skill(s) | Prompt file | Verify before moving on | Git tag |
|---|---|---|---|---|---|---|
| 0 | **Spec** | `spec-analyst` | story-to-acceptance-criteria, estimate-story | [prompts/01-phase0-spec.md](prompts/01-phase0-spec.md) | Every FR and NFR is testable. The user stories have negative acceptance criteria. The OpenAPI file lints. An out-of-scope list exists | `phase-0-spec` |
| 1 | **Architecture** | `architect` | design-rest-endpoint | [prompts/02-phase1-architecture.md](prompts/02-phase1-architecture.md) | C4 and sequence diagrams render. Ownership is enforced in the service and repository. RDS is private. ADRs list alternatives | `phase-1-architecture` |
| 2 | **Backend** | `backend-dev` | design-rest-endpoint, write-flyway-migration, write-unit-tests | [prompts/03-phase2-backend.md](prompts/03-phase2-backend.md) | `mvn -B verify` is green. A manual `curl` of register → login → CRUD works. A missing token returns 401 JSON. Another user's task returns 404 | `phase-2-backend` |
| 3 | **Frontend** | `frontend-dev` | write-unit-tests | [prompts/04-phase3-frontend.md](prompts/04-phase3-frontend.md) | lint, test and build are green. Components make no direct axios calls. Field errors show. An expired token redirects to login | `phase-3-frontend` |
| 4 | **Iterate / vibe** | dev agents → `qa-engineer` → `code-reviewer` | write-unit-tests | [prompts/05-phase4-iterate-vibe.md](prompts/05-phase4-iterate-vibe.md) and [debug-labs/](debug-labs/) | You can explain the root cause. A regression test fails without the fix. The diff is minimal. Security wasn't weakened | `phase-4-iterate` |
| 5 | **Tests** | `qa-engineer` | write-unit-tests, story-to-acceptance-criteria | [prompts/06-phase5-tests.md](prompts/06-phase5-tests.md) | Every acceptance criterion maps to a test. Coverage is ≥ 70%. Breaking the ownership rule turns a test red. The tests aren't flaky | `phase-5-tests` |
| 6 | **Docker** | `devops-engineer` | dockerize-service | [prompts/07-phase6-docker.md](prompts/07-phase6-docker.md) | A clean-clone `docker compose up --build` works. Containers run as non-root. Deep-link refresh works. Images contain no secrets | `phase-6-docker` |
| 7 | **CI** | `devops-engineer` | github-actions-pipeline | [prompts/08-phase7-ci.md](prompts/08-phase7-ci.md) | actionlint is clean. A deliberately broken test turns CI red. Images are built only after the tests pass. The JaCoCo artifact is uploaded | `phase-7-ci` |
| 8 | **AWS** | `devops-engineer` → `security-reviewer` | security-review-checklist | [prompts/09-phase8-aws.md](prompts/09-phase8-aws.md) | `terraform validate` passes. RDS isn't public. The bucket is OAC-only. No keys are in CI. **You run `terraform destroy` afterwards** | `phase-8-aws` |
| 9 | **Review** | `security-reviewer`, `code-reviewer` | security-review-checklist | [prompts/10-phase9-review.md](prompts/10-phase9-review.md) | Every requirement ID is ✅. Must-fix items are closed with regression tests. `docs/retro.md` is written | `phase-9-review` |

Start with [prompts/00-prompt-engineering.md](prompts/00-prompt-engineering.md), which covers weak versus strong prompts and the Role, Context, Constraints, Output and Verification structure.

### Tagging each phase
```bash
git add -A && git commit -m "Phase 2: backend from spec"
git tag phase-2-backend
git diff phase-1-architecture phase-2-backend --stat     # what did this phase change?
```

### Which tool for which phase?
Ch 1 suggests a mix. Any of these tools can run any phase, because the agents, skills and prompts are plain markdown.

| Tool | Strength (Ch 1) | Good phases | How it picks up the project rules |
|---|---|---|---|
| **Claude Code** | Deep reasoning, architecture, "analyze before acting" | 0, 1, 4, 9 | `CLAUDE.md` (imports `AGENTS.md`), `.claude/agents/`, `.claude/skills/` |
| **Codex** | Structured multi-file tasks with skills | 2, 3, 5, 6, 7 | `AGENTS.md`. For skills, copy the `.claude/skills/*` folders into Codex's skills directory (see the Codex docs) or point the agent at them |
| **GitHub Copilot** | Inline coding, quick tests and edits inside the IDE | 2–5 (inner loop) | Copy the key rules from `AGENTS.md` into the repo-root `.github/copilot-instructions.md`. Use `agents/*.md` as custom agents |
| **Cursor** | Conversational edits in the codebase | 3, 4 | `AGENTS.md` and `agents/*.md` as context |

### Agents and skills (Ch 1, "Agents and Skills")
- An **agent** is *a role-oriented worker, defined by responsibility*: [`agents/README.md`](agents/README.md)
- A **skill** is *a repeatable capability or workflow that an agent uses*: [`.claude/skills/`](.claude/skills/)

| Skill | Used by | What it produces |
|---|---|---|
| [story-to-acceptance-criteria](.claude/skills/story-to-acceptance-criteria/SKILL.md) | spec-analyst, qa | INVEST user story with Given/When/Then criteria and test ideas |
| [design-rest-endpoint](.claude/skills/design-rest-endpoint/SKILL.md) | architect, backend | OpenAPI diff, status codes, validation, ownership and an implementation plan |
| [write-flyway-migration](.claude/skills/write-flyway-migration/SKILL.md) | backend | Additive `V{n}__*.sql`, an entity diff and rollback notes |
| [write-unit-tests](.claude/skills/write-unit-tests/SKILL.md) | backend, frontend, qa | Acceptance-criteria-driven tests and a coverage report |
| [dockerize-service](.claude/skills/dockerize-service/SKILL.md) | devops | Multi-stage, non-root Dockerfile and a compose entry |
| [github-actions-pipeline](.claude/skills/github-actions-pipeline/SKILL.md) | devops | Monorepo-aware CI and an OIDC deploy |
| [security-review-checklist](.claude/skills/security-review-checklist/SKILL.md) | security, code reviewer | Severity-ranked findings with evidence |
| [estimate-story](.claude/skills/estimate-story/SKILL.md) | spec-analyst | Story points, a PERT range and risks (links to the [Ch 10 lab](../labs/ch10-estimation/)) |

---

## Extension exercises (each one is a full SDD loop)
Change the **spec first**, then run the phases again for that slice:
1. **Task priority** (LOW, MEDIUM, HIGH) with sorting. This exercises spec → migration `V2` → API → UI → tests.
2. **Refresh tokens** in httpOnly cookies (out of scope in v1, see ADR 0001). Write a new ADR.
3. **Email reminders** for tasks due tomorrow (spec §9). This needs a scheduler, so think about idempotency.
4. **Playwright E2E** for register → create → complete. Add it to CI.
5. **Pagination** for the task list (NFR-6 at 10,000 tasks). It changes the contract, so it needs a new API version or an additive parameter.
6. **Predict overdue tasks** with the Ch 15 ML lab, using exported task data.

---

## Chapter links
| Chapter | How this capstone supports it |
|---|---|
| **Ch 1: Software Engineering Career in the Age of Agentic Development** | The whole capstone: prompt engineering ([00](prompts/00-prompt-engineering.md)), vibe coding ([phase 4](prompts/05-phase4-iterate-vibe.md)), SDD ([specs/](specs/), [sdd-walkthrough](docs/sdd-walkthrough.md)), agents and skills, AGENTS.md and CLAUDE.md setup, and the Task Manager walkthrough (architecture, backend, frontend, tests, Docker, AWS, CI/CD) |
| Ch 2: TDD and refactoring | Regression-test-first bug fixes (phase 4), the `write-unit-tests` skill · [labs/ch02-tdd-refactoring](../labs/ch02-tdd-refactoring/) |
| Ch 4: Git workflow | Phase tags, one commit per phase, PRs that go through CI · [labs/ch04-git-workflow](../labs/ch04-git-workflow/) |
| Ch 5–6: Agile and Scrum | User stories, acceptance criteria and the Definition of Done in [AGENTS.md](AGENTS.md) · [labs/ch06-scrum-kit](../labs/ch06-scrum-kit/) |
| Ch 7: Professional software frameworks | Spring Boot, Spring Data JPA (Hibernate ORM), JUnit 5 and React in practice: [backend/](backend/), [frontend/](frontend/) |
| Ch 8: Quality strategies | Acceptance-criteria traceability, risk-based tests for auth and ownership · [labs/ch08-quality-strategies](../labs/ch08-quality-strategies/) |
| Ch 9: CI and quality gates | [capstone-ci.yml](../.github/workflows/capstone-ci.yml), the JaCoCo 70% gate · [labs/ch09-ci-quality-gates](../labs/ch09-ci-quality-gates/) |
| Ch 10: Estimation | The [`estimate-story`](.claude/skills/estimate-story/SKILL.md) skill · [labs/ch10-estimation](../labs/ch10-estimation/) |
| Ch 11: Design patterns and UML | Layered architecture, C4 and sequence diagrams in [architecture.md](docs/architecture.md), [ADRs](docs/adr/) · [labs/ch11-design-patterns-uml](../labs/ch11-design-patterns-uml/) |
| Ch 12: Secure SDLC | NFR-1, the [security-review-checklist](.claude/skills/security-review-checklist/SKILL.md), the `security-reviewer` agent, the Terraform hardening · [labs/ch12-secure-sdlc](../labs/ch12-secure-sdlc/) |
| Ch 13: Databases | Flyway, indexes for NFR-6, [ADR 0002](docs/adr/0002-flyway-for-schema-migrations.md) · [labs/ch13-databases](../labs/ch13-databases/) |
| Ch 15: Intro to ML | Extension exercise 6 · [labs/ch15-ml-intro](../labs/ch15-ml-intro/) |
| Ch 17–18: Craft and ethics | Release tags, runbook notes in [infra/terraform/README.md](infra/terraform/README.md), the retrospective in phase 9 · [labs/ch17-18-craft-ethics](../labs/ch17-18-craft-ethics/) |

---

## Safety notes
- `.env.example` holds **development-only** values. Never commit `.env`, and generate a real `APP_JWT_SECRET` with `openssl rand -base64 48`.
- `infra/terraform` creates **billable** AWS resources when you apply it. Read its [cost warning](infra/terraform/README.md) and run `terraform destroy` when you're done.
- Treat every agent's output as a pull request from a fast but junior teammate: **run it, test it, review it.**
