# SDD walkthrough: from spec to running code with a team of agents

> Book: Ch 1, "Spec Driven Development (SDD)", "Split Work Across Agents", "A Concrete Iteration Cycle" and "Common Mistakes".
> *"The specification becomes the source of truth."* · *"That cycle, prompt, generate, validate, test, review, is how you mature quickly as a developer."*

This document tells the story of how the Task Manager is built the SDD way: who did what, in which order, and where the human stepped in. Use it as a model for your own run through [`../README.md#build-it-yourself-the-agentic-way`](../README.md#build-it-yourself-the-agentic-way), and for the retrospective you will write at the end.

---

## The cast
| Role | Who | Defined in |
|---|---|---|
| **Orchestrator** (accountable engineer) | **You** | This book |
| Spec analyst | Agent | [`agents/spec-analyst.md`](../agents/spec-analyst.md) |
| Architect | Agent | [`agents/architect.md`](../agents/architect.md) |
| Backend dev / Frontend dev | Agents | [`agents/backend-dev.md`](../agents/backend-dev.md), [`agents/frontend-dev.md`](../agents/frontend-dev.md) |
| QA engineer | Agent | [`agents/qa-engineer.md`](../agents/qa-engineer.md) |
| DevOps engineer | Agent | [`agents/devops-engineer.md`](../agents/devops-engineer.md) |
| Security reviewer / Code reviewer | Agents (read-only) | [`agents/security-reviewer.md`](../agents/security-reviewer.md), [`agents/code-reviewer.md`](../agents/code-reviewer.md) |

The agents share one rulebook, [`AGENTS.md`](../AGENTS.md), and one truth, [`specs/`](../specs/). The agents do the work, and the orchestrator decides what is accepted.

```mermaid
flowchart LR
    idea([Idea]) --> SA[spec-analyst] --> spec[(specs/)]
    spec --> AR[architect] --> arch[(docs/)]
    spec --> BE[backend-dev]
    spec --> FE[frontend-dev]
    arch --> BE & FE
    BE & FE --> QA[qa-engineer]
    QA --> DO[devops-engineer]
    DO --> SR[security-reviewer] --> CR[code-reviewer]
    CR -- "prioritized fix list" --> BE & FE & DO
    CR -- "approve" --> tag([git tag])
    you{{"👤 You review every arrow"}} -.-> SA & AR & BE & FE & QA & DO & SR & CR
```

---

## Phase 0: The spec comes first
The orchestrator starts with a vague idea: *"a secure task tracker for individuals."* The spec analyst turns it into [`01-product-spec.md`](../specs/01-product-spec.md), which has seven numbered FRs, six NFRs, six user stories with Given/When/Then criteria, a data model, and an explicit out-of-scope list. It also produces the binding contract, [`02-openapi.yaml`](../specs/02-openapi.yaml).

**Human review caught the kinds of gaps that agents usually leave:**
- "Users can't see other users' tasks" was not testable. It became **FR-6: respond 404, so the task's existence is not revealed.** That single sentence later drives a service rule, a repository query shape, and three tests.
- "Show overdue tasks" had no definition. It became **due date before today and status ≠ DONE** (FR-7). Is today overdue? No. That is a boundary test.
- "Good performance" became **NFR-6: p95 < 300 ms for 1,000 tasks per user**, which justifies the two composite indexes.
- Refresh tokens appeared in the first draft, because generic login prompts include them. They were moved to **out of scope**, which stops every later agent from building them.

> **Lesson:** every ambiguity you leave in the spec becomes a guess in the code, and every agent guesses differently.

## Phase 1: Architecture before implementation
The architect reads only the spec and produces [`architecture.md`](architecture.md) (C4, sequence and ER diagrams, AWS topology, risks) plus four ADRs. The orchestrator challenges it:
- *"Why not Redis for sessions?"* → [ADR 0001](adr/0001-stateless-jwt-authentication.md): stateless JWT, alternatives recorded.
- *"Will the SPA fallback break the API's 404s?"* → [ADR 0004](adr/0004-spa-on-s3-cloudfront.md): use a CloudFront Function instead of a distribution-wide error page.

## Phases 2–3: Parallel implementation from one contract
Because the contract exists, the backend and frontend agents can work **in parallel**, without talking to each other. Both conform to `02-openapi.yaml`:
- **Backend:** `TaskRequest` and `Task` DTOs with the exact field names (`dueDate`, `overdue`, `createdAt`), Bean Validation limits copied from the spec, one `@RestControllerAdvice` that produces the NFR-2 error shape, and every repository call scoped by `userId`.
- **Frontend:** `types/api.ts` mirrors the same schemas. The services are the only HTTP callers, and `/api` is relative so nginx or CloudFront can proxy it.

The orchestrator's job here is **plan first, then implement**: ask for the plan, check it against the spec, and only then let the agent write files.

## Phase 4: The iteration cycle in practice
The first generated version almost never satisfies every acceptance criterion. These are the failure patterns the review loop is designed to catch. The book's Ch 1 debug prompt targets the first one, and [`../debug-labs/`](../debug-labs/) lets you practice them:

| Symptom (validate) | Typical root cause | Correction (prompt or spec) | Regression test (test) |
|---|---|---|---|
| Authenticated calls return **403** after login | The JWT filter isn't registered before `UsernamePasswordAuthenticationFilter`, or authorities are missing | A focused debug prompt with context (Ch 1, iteration-cycle Step 4) | "secured endpoint accepts valid token" |
| Unauthenticated call returns **403 HTML** instead of **401 JSON** | No custom `AuthenticationEntryPoint` | Point to NFR-2 and US-2 in the prompt | "missing token → 401 ErrorResponse" |
| User B can `GET` user A's task | `findById(id)` instead of `findByIdAndUserId(id, userId)` | Quote FR-6 to the agent | Testcontainers: two users, expect 404 |
| A due date of today shows as overdue | `!isAfter` vs `isBefore` | Make the boundary explicit in FR-7 | A unit test with a fixed `Clock` |
| `sort=anything` causes a 500 | No allow-list | Add the allow-list to the design-rest-endpoint skill | MockMvc: bad sort → 400 |
| Deep link `/tasks` returns 404 after refresh | No SPA fallback in nginx or CloudFront | Add it to the dockerize-service skill | A manual check in the Phase 6 checklist |

Each row follows the same loop: **prompt → generate → validate (run it) → test (add the regression test first) → review.** When the root cause was an unclear prompt or spec, the fix goes there too: into the spec, `AGENTS.md` or a skill. That way, the next generation doesn't repeat the mistake.

## Phase 5: Tests come from acceptance criteria, not from code
The QA agent produces a **traceability table** (acceptance criterion → test) *before* it writes tests. Tests derived from the implementation only confirm what the code already does. Tests derived from acceptance criteria catch drift. A quick sanity check: remove the `userId` filter by hand, and at least one test must go red.

## Phases 6–8: Make it run anywhere
The DevOps agent containerizes both apps, writes [`docker-compose.yml`](../docker-compose.yml), CI ([`capstone-ci.yml`](../../.github/workflows/capstone-ci.yml)), Terraform ([`../infra/terraform/`](../infra/terraform/)) and an optional OIDC deploy workflow. The orchestrator's checks are concrete: a clean-clone `docker compose up`, `actionlint`, `terraform validate`, *"Is RDS public?"* and *"Are there any long-lived keys?"*

## Phase 9: Independent review, then fix
The security reviewer and code reviewer run as **separate, read-only** agents, so neither is anchored on the implementer's reasoning or on the other reviewer's findings. Each returns evidence-backed findings, ordered by severity. Must-fix items go back to the dev agents, one at a time, each with a regression test. Only after an **APPROVE** with every requirement ID ✅ does the orchestrator tag the release.

---

## The review loop at a glance
```mermaid
sequenceDiagram
    actor You
    participant Dev as Dev agent
    participant QA as QA agent
    participant Rev as Review agents
    You->>Dev: spec-anchored prompt (plan first)
    Dev-->>You: plan
    You->>Dev: approve / correct plan
    Dev-->>You: code + build output
    You->>You: run it (validate)
    You->>QA: acceptance-criteria tests
    QA-->>You: tests + coverage + gaps
    You->>Rev: review (read-only)
    Rev-->>You: prioritized fix list
    loop until APPROVE
        You->>Dev: fix one item + regression test
        Dev-->>You: diff + green build
    end
    You->>You: update spec / AGENTS.md / skills with lessons
```

## Your retrospective (portfolio artifact)
Create `docs/retro.md` with one row per issue:

| Phase | What the agent produced | How I detected it (test, review, manual run) | Root cause (prompt, spec or agent) | What I changed (prompt, spec, AGENTS.md or skill) |
|---|---|---|---|---|

> *"Employers will be impressed not only that you used AI, but that you used it responsibly and professionally."* (Ch 1)
