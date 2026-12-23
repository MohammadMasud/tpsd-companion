# Lab 03: "Bob can see Alice's task"

A security bug: broken object-level authorization (OWASP API Security Top 10, **API1:2023 BOLA**). The API stays authenticated, but it no longer checks *whose* task it is.

## Symptom
- Any logged-in user can `GET`, `PUT` or `DELETE /api/tasks/{id}` for **any** id, including tasks owned by other users. That violates **FR-6** and US-5 ("another user's task id returns 404").
- Listing (`GET /api/tasks`) still looks correct, which is why manual testing misses it.
- `TaskApiIT.cannotAccessAnotherUsersTask` fails (it needs Docker): Bob gets **200** for Alice's task.
- `TaskServiceTest$Ownership` fails too. Work out *why* those unit tests fail, because it says something about how mocks pin down behavior.

## Apply
```bash
cd capstone
git apply debug-labs/03-ownership-leak/break.patch
(cd backend && ./mvnw -B test -Dtest='TaskApiIT,TaskServiceTest')
```

Reproduce by hand:
```bash
A=$(curl -s localhost:8080/api/auth/register -H 'Content-Type: application/json' -d '{"username":"alice3","password":"password123"}' | jq -r .token)
B=$(curl -s localhost:8080/api/auth/register -H 'Content-Type: application/json' -d '{"username":"bob3","password":"password123"}' | jq -r .token)
ID=$(curl -s localhost:8080/api/tasks -H "Authorization: Bearer $A" -H 'Content-Type: application/json' -d '{"title":"Alice private"}' | jq .id)
curl -i localhost:8080/api/tasks/$ID -H "Authorization: Bearer $B"          # expected 404, gets 200
curl -i -X DELETE localhost:8080/api/tasks/$ID -H "Authorization: Bearer $B" # expected 404, gets 204
```

## Hint
<details><summary>Show hint</summary>

Authentication answers "who are you?". Authorization answers "may you touch *this* object?". Follow the task id from the controller down to the SQL. At which point should the owner's id be part of the query?
</details>

## Debugging prompt (book style)
```
Context:
Spring Boot 3.3 task API with JWT auth. Each task belongs to one user (tasks.user_id). Spec FR-6: a user
cannot read, update or delete another user's task, and the API must answer 404 (not 403) so the task's
existence is not revealed. The controller passes the authenticated user's id to TaskService for every call.

Problem:
A security test shows that user B gets 200 for GET /api/tasks/{id} of user A's task, and 204 for DELETE.
The list endpoint is still correctly scoped. TaskApiIT.cannotAccessAnotherUsersTask fails.

Here is the code:
[paste TaskController.java, TaskService.java and TaskRepository.java]

Analyze and fix:
- How the ownership check is supposed to work for get, update and delete
- Why the current code ignores it
- Whether 404 or 403 is the right response here, and why (see FR-6)

Explain what was wrong, classify the vulnerability (OWASP category), and list every endpoint that was
affected. Fix it so that the owner check cannot be forgotten by future methods, and make sure a test
fails without your fix.
```

## What a good fix looks like
- `findOwnedTask` uses `taskRepository.findByIdAndUserId(taskId, userId)` again, so the owner check happens **in the query**. There is no "load, then compare in Java" step to forget.
- The response for someone else's task stays **404** with the standard error body.
- Good agents also suggest a guard against regressions, for example an ArchUnit rule or a code-review checklist item ("no `findById` on owned aggregates in services"). Discuss it with the agent.

**Stretch:** ask the agent to review `../.claude/skills/security-review-checklist/` and point out which checklist item would have caught this in code review.
