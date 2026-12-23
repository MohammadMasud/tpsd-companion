# Debug labs: break it, then fix it with an agent

> Book: Chapter 1, "Step 4: Iterative Improvement" and the bug-fix prompt ("The login API returns 401 even with correct credentials... Analyze and fix").

Each lab is a small patch that puts a **realistic bug** into the working backend in [`../backend`](../backend). You apply it, observe the symptom the way a user or a CI run would, and then debug it **with your coding agent** by using a focused prompt. The goal is to practice how to frame a problem for an agent and how to **verify** its fix. Producing a fix is not enough.

| Lab | Bug class | Symptom | Caught by | Needs Docker? |
|---|---|---|---|---|
| [01-jwt-filter-403](01-jwt-filter-403/) | Security config (the book's case) | Login works, then every `/api/tasks` call returns **403** | `TaskControllerTest` | no |
| [02-n-plus-one-task-list](02-n-plus-one-task-list/) | Performance: N+1 and a full table scan | The task list gets slower as *other* users add tasks | `TaskListQueryCountIT` | yes |
| [03-ownership-leak](03-ownership-leak/) | Security: broken object-level authorization | Bob can read, edit and delete Alice's task | `TaskApiIT`, `TaskServiceTest` | partly |
| [04-overdue-timezone](04-overdue-timezone/) | Time zone / off-by-one | Tasks due **today** show as overdue in the evening | `TaskServiceTest$TimeZones` | no |

## How to run a lab

All commands run from `capstone/`.

```bash
# 1. Start from a green build
(cd backend && ./mvnw -B verify)

# 2. Break it
git apply debug-labs/01-jwt-filter-403/break.patch

# 3. Watch it fail (tests, or run the app and use curl, see the lab's README)
(cd backend && ./mvnw -B test)

# 4. Debug with your agent by using the prompt in the lab's README. Do NOT show it the patch file.

# 5. Verify the fix: the full build is green again and the regression test passes
(cd backend && ./mvnw -B verify)

# Give up or reset? Undo the patch:
git apply -R debug-labs/01-jwt-filter-403/break.patch    # or: git checkout -- backend
```

Without Java 21 on your machine, replace `./mvnw` with the Docker command from [`../backend/README.md`](../backend/README.md#test-it).

## Rules of the game
1. **Don't read `break.patch` first.** It is the answer key. Start from the symptom, like you would at work.
2. **Give the agent context, then a task, then ask it to explain.** Every lab prompt follows the same shape: what the system is, what you observe, what you expect, the relevant code, then "Analyze and fix" and "Explain what was wrong".
3. **Make the agent prove it.** Ask for a failing test that reproduces the bug *before* the fix (AGENTS.md: "every bug fix comes with a regression test that fails before the fix"). Several labs already have one, so ask the agent to find it.
4. **Review the diff yourself.** A fix that adds `permitAll()`, deletes a test or loosens an assertion is not a fix.
