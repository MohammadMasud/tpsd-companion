# Blameless postmortem: `<incident title>` (PM-`<n>`)

> Book: Chapter 12, *Controlling* (feed the outcome back into planning to improve), Chapter 17, *Debugging* (look for what changed, use deductive reasoning, see the data yourself rather than rely on second-hand reports) and Chapter 18 (transparency is "the mother of all remedies").
>
> **Blameless** means we assume everyone acted reasonably given what they knew at the time. We ask *what* and *how*, not *who*. People are not root causes. Systems, processes and missing safeguards are. A blameless culture is what makes people report problems early.

| | |
|---|---|
| **Date of incident** | *2026-03-02* |
| **Authors** | *names* |
| **Status** | Draft / Reviewed / Actions complete |
| **Severity** | *SEV-2* |
| **Duration** | *detected 03:12, mitigated 03:41, resolved 09:30 UTC* |
| **Impact** | *~18% of task-list requests failed for 29 minutes. No data loss* |

## 1. Summary (3–5 sentences, readable by anyone in the company)
*A release changed the overdue calculation so that tasks due today counted as overdue, and a new dashboard query without an index exhausted DB connections under morning load. The API returned 5xx errors for 18% of requests until we rolled back.*

## 2. Timeline (UTC)
| Time | Event |
|---|---|
| *02:55* | *v1.1.0 deployed by the pipeline* |
| *03:12* | *alert `api-5xx-rate-high` fires; on-call acknowledges* |
| *03:20* | *on-call correlates with the deploy (runbook step 1)* |
| *03:41* | *rollback to v1.0.3 completes, errors drop to baseline* |
| *09:30* | *fix + index migration released as v1.1.1* |

## 3. Root cause(s) and contributing factors
Use "5 whys" on each causal chain, and stop at something you can change.
1. *Why did requests fail?* The connection pool was exhausted.
2. *Why?* The summary query did a sequential scan of 1M rows.
3. *Why?* The migration that adds `(user_id, due_date)` was in a separate PR that hadn't been merged.
4. *Why wasn't it caught?* The staging data had 1,000 rows, so the query was fast there.
5. *Why?* There is no performance test with production-like volume (NFR-6 isn't checked in CI).

**Contributing:** a commit labeled `refactor:` changed behavior (`<` became `<=`), so the reviewer skimmed it.

## 4. What went well
- *The alert fired within 2 minutes, and the runbook's "check the last deploy" step pointed straight at the cause*

## 5. What went poorly / where we got lucky
- *The rollback took 21 minutes because the pipeline rebuilt the image instead of reusing it*

## 6. Action items
| # | Action | Type (prevent / detect / mitigate) | Owner | Due | Ticket |
|---|---|---|---|---|---|
| 1 | *Load test with 1M tasks in CI nightly (NFR-6)* | detect | | | |
| 2 | *Rollback reuses the previous image (target < 5 min)* | mitigate | | | |
| 3 | *PR template: "does this change behavior?" plus a commit-type lint* | prevent | | | |
| 4 | *Regression test: due today is not overdue* | prevent | | | |

## 7. Lessons and feedback to planning
- *Update the threat model and capacity plan? Update the runbook? Update the Definition of Done?*

---
**Review checklist:** no names in the root-cause section, every action has an owner and a date, the summary is jargon-free, and the document is shared widely (transparency).
