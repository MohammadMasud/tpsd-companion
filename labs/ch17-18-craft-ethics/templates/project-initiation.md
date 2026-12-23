# Project initiation one-pager: `<project name>`

> Book: Chapter 17, *Project initiation*. Estimate bottom-up rather than giving a "ballpark figure" off the cuff (the Law of Large Numbers: optimistic and pessimistic errors cancel out at fine granularity). Communicate the vision and keep the architecture diagram visible to everyone. Plan how to decouple from enterprise assets. Don't assume the project will be short-lived.
> *Team building* adds: make ownership explicit, in writing.
>
> The example values in *italics* describe the capstone Task Manager. Replace them.

| | |
|---|---|
| **Date / version** | *2026-01-05 / v0.3* |
| **Sponsor** | *name, role* |
| **Owner (accountable)** | *one named person, not "the team"* |
| **Status** | Draft / In review / Approved |

## 1. Problem statement (not a solution)
*Individuals lose track of personal tasks across sticky notes and email. They miss due dates and can't see what is overdue.*
> Chapter 17 (*Requirement Gathering*): peel away "camouflaged solutions" until you reach the real problem. If this section names a technology, rewrite it.

## 2. Vision (one sentence anyone on the team can repeat)
*One secure place to create, see, filter and finish your tasks.*

## 3. Goals and measures
| Goal | Measure | Target |
|---|---|---|
| *Users finish more tasks on time* | *share of tasks DONE before the due date* | *≥ 70% after 3 months* |
| *Fast enough to feel instant* | *task list p95 latency (NFR-6)* | *< 300 ms* |

## 4. Scope
**In:** *FR-1 … FR-7 in `capstone/specs/01-product-spec.md`*
**Out (v1):** *sharing, refresh tokens, email reminders, roles beyond User*

## 5. Bottom-up estimate
Break the work down until every item is two days or less, estimate each item, then roll up. Use a three-point estimate for risky items.

| ID | Work item | Optimistic | Likely | Pessimistic | Expected (O+4L+P)/6 |
|---|---|---|---|---|---|
| *E-1* | *Registration + login with JWT* | *2d* | *3d* | *6d* | *3.3d* |
| *E-2* | *Task CRUD + validation* | *2d* | *3d* | *5d* | *3.2d* |
| *E-3* | *Dashboard summary + overdue highlight* | *1d* | *2d* | *4d* | *2.2d* |
| … | | | | | |
| | **Total (plus contingency of __%)** | | | | |

See `labs/ch10-estimation/` for COCOMO, function points and the cone of uncertainty.

## 6. Architecture at a glance
*Paste or link the diagram (React SPA, Spring Boot API, PostgreSQL, on AWS). Print it. Put it on the team wiki and on the wall.*

**Dependencies on enterprise or shared assets** (Chapter 17: plan to decouple):
| Asset | What we use it for | Exit strategy if it limits us |
|---|---|---|
| *Corporate SSO* | *login (future)* | *keep auth behind an interface, with JWT login as the fallback* |

## 7. Team and ownership (RACI)
| Area | Responsible | Accountable | Consulted | Informed |
|---|---|---|---|---|
| *Backend API* | | | | |
| *Security (Lab 12)* | | | | |
| *Release & operations* | | | | |

## 8. Risks and assumptions
| Risk or assumption | Likelihood | Impact | Mitigation | Owner |
|---|---|---|---|---|
| *"This is a short project", but it may live for years* | *M* | *H* | *invest in CI, tests and docs from day 1* | |

## 9. Operational plan, from day 1
Chapter 17 (*Operational Excellence*): plan support and training **now**, not in the crunch before release.
- Support model and on-call: *…* (see `oncall-handoff.md`)
- Runbook owner: *…* (see `runbook.md`)

## 10. Decision log
| Date | Decision | Alternatives considered | Why |
|---|---|---|---|
