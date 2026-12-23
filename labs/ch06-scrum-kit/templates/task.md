# Task: <verb + object>

> Book: Chapter 6, "(User Story) Task". Tasks are the team's micro-plan for a story, created by the
> **whole team** in sprint planning. A Developer **pulls** a task and owns it; nobody assigns it.
> Size: 4 hours or less is desirable, 4-8 hours is OK, more than 8 hours must be split.

| Field | Value |
|---|---|
| Parent story | US-__ |
| Estimate (hours) | (<= 8) |
| Owner (self-assigned) | |
| Slice | by layer (UI / logic / data / API), by technology, or by component |
| Created | in sprint planning / added during the sprint |

## Definition of the task

What will be different when this task is done? One or two sentences.

## Done when

- [ ] Code and tests committed on a branch, pull request open
- [ ] Peer review done
- [ ] Story's acceptance criteria that this task covers are verified

---

### Example tasks for US-11 (overdue highlight)

| Task | Hours | Slice |
|---|---|---|
| Overdue rule in `TaskService` (due < today and status != DONE) | 2 | logic |
| Unit tests for the overdue rule, including time zones | 3 | logic |
| Overdue badge and highlight style on the dashboard | 4 | UI |
| Component test for the highlight | 2 | UI |
