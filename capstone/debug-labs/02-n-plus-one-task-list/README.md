# Lab 02: "The task list gets slower every week"

A performance bug: the result is correct, but the cost grows with the size of the **whole** table and the number of users. It is an N+1 select hidden behind an innocent-looking refactor.

## Symptom
- `GET /api/tasks` still returns the right tasks, but its latency grows as *other users* add tasks. That breaks **NFR-6** (p95 under 300 ms for 1,000 tasks per user).
- With SQL logging on, one request to list *my* tasks runs one `select ... from tasks` **without** a `where user_id = ?`, followed by one `select ... from users where id = ?` **per distinct task owner**.
- `TaskListQueryCountIT` fails. It expects exactly **1** SQL statement and sees `1 + number of users`.
- Some `TaskServiceTest` list tests also fail, because the service no longer calls the user-scoped repository methods. That is a second clue.

## Apply
```bash
cd capstone
git apply debug-labs/02-n-plus-one-task-list/break.patch
(cd backend && ./mvnw -B test -Dtest='TaskListQueryCountIT,TaskServiceTest')   # the IT needs Docker
```

See the queries yourself while the app runs (Option B in the backend README):
```bash
cd backend
SPRING_JPA_SHOW_SQL=true ./mvnw spring-boot:run
# register two users, create a few tasks for each, then call GET /api/tasks as one of them and read the log
```

## Hint
<details><summary>Show hint 1</summary>

Count the queries per request, not the milliseconds. How many SQL statements *should* "give me my tasks" need? Which `where` clause is missing?
</details>

<details><summary>Show hint 2</summary>

What does `FetchType.EAGER` on a `@ManyToOne` do when you load a list of entities with JPQL (which is what `findAll(Sort)` does)? Hibernate cannot join it in the same query, so it issues a follow-up select for each owner.
</details>

## Debugging prompt (book style)
```
Context:
Spring Boot 3.3 + Spring Data JPA (Hibernate 6) + PostgreSQL 16. Task has a @ManyToOne User owner.
Table tasks has indexes on (user_id, status) and (user_id, due_date). TaskService.list(userId, status, sort)
backs GET /api/tasks. Non-functional requirement NFR-6: p95 under 300 ms for 1,000 tasks per user.

Problem:
The endpoint returns correct data but got slower as the number of users grew. With SQL logging, a single
request runs one "select ... from tasks order by ..." with no user filter, then one
"select ... from users where id=?" per distinct owner. TaskListQueryCountIT expects 1 statement and fails.

Here is the code:
[paste Task.java, TaskService.list(...) and TaskRepository.java]

Analyze and fix:
- How many queries this request should need, and why it runs more
- The fetch strategy of the owner association
- Where filtering should happen (database versus Java) and whether the existing indexes can be used

Explain what was wrong: name both problems (the N+1 and the unscoped query), explain why each one scales
badly, and say why filtering every user's tasks in memory is also a security smell. Then fix it and show
me the query count before and after.
```

## What a good fix looks like
- Restore `FetchType.LAZY` on `Task.user`. The JPA default for `@ManyToOne` is EAGER, so the fetch type must be stated explicitly.
- Filter in the database again with `findAllByUserId` and `findAllByUserIdAndStatus`, so PostgreSQL can use the `(user_id, …)` indexes and only my rows are read.
- `TaskListQueryCountIT` and `TaskServiceTest` are green.

**Stretch:** ask the agent to run `EXPLAIN ANALYZE` for the list query with 100,000 tasks spread across 100 users, before and after the fix. Then ask it whether the summary queries use the indexes too.
