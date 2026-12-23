# Debugging journal: `<bug title / ticket>`

> Book: Chapter 17, *Debugging*: "the true manifestation of the art of software development". It can be learned but not taught. The book's five arts are the structure of this journal:
> 1. Look for **what has changed** before the software broke.
> 2. **Don't discount anything.** Most bugs are silly mistakes.
> 3. Use **deductive reasoning** to narrow down until the problem is isolated.
> 4. Use **tools to gather data**. See the problem yourself instead of relying on second-hand descriptions.
> 5. Respect your **intuition**, then verify it.
>
> Write entries **as you go**, with timestamps. A journal turns "I tried a bunch of stuff" into evidence you can share, and it makes a great PR description or postmortem input.

| | |
|---|---|
| **Reported by / when** | *support ticket #42, 2026-03-02 08:10* |
| **Symptom (in the reporter's words)** | *"Tasks due today show as overdue"* |
| **Symptom (as I reproduced it)** | *`is_overdue(task_due_2026-03-01, today=2026-03-01)` returns True* |
| **Environment** | *prod v1.1.0; reproduced locally on `main` @ abc1234* |

## 1. Reproduce
- Minimal steps: *…*
- Reproduction script or test: *`check_overdue.py` (Lab 4)*. **No reproduction, no fix.**

## 2. What changed? (art 1)
| Change | When | Suspicious? |
|---|---|---|
| *deploy v1.1.0 (13 commits since v1.0.0)* | *yesterday* | *yes* |
| *config / feature flag / data / dependency / infrastructure* | | |
Tools: `git log v1.0.0..v1.1.0`, `git bisect run`, deploy history, dependency diff.

## 3. Hypotheses log (arts 2, 3 and 5)
| # | Time | Hypothesis | Experiment | Result | Conclusion |
|---|---|---|---|---|---|
| 1 | *08:30* | *time zone: the server runs in UTC, the user is in UTC-5* | *run the check with TZ=America/New_York* | *still fails* | *rejected* |
| 2 | *08:45* | *comparison operator changed* | *`git bisect run python3 ../check_overdue.py`* | *first bad commit: "refactor: simplify date comparison"* | *confirmed* |
Rule: change **one thing** per experiment, and write down what you expected **before** you run it.

## 4. Data gathered (art 4)
- Logs, stack traces, debugger sessions, `EXPLAIN` plans, metrics, screenshots: *paste or link them*

## 5. Root cause
*`<` became `<=` in `is_overdue`, in a commit labeled as a refactor.*

## 6. Fix and verification
- Regression test added first, and it fails: *`test_task_due_today_is_not_overdue`*
- Fix: *…* The test passes, and the full suite passes
- Verified in: *staging, with production-like data*

## 7. What would have caught this earlier?
*A boundary-value test for the due date (yesterday, today, tomorrow). Reviewers asking "does this refactor change behavior?"*

## 8. Time spent and what I learned
*1h 40m. Bisect found it in 4 steps. I should have started there, not with time zones.*
