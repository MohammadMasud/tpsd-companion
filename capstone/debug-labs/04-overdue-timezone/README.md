# Lab 04: "My task is overdue, but it's due today"

A date and time bug: an off-by-one day that only appears for some users at some hours. It works on the developer's machine in UTC, and breaks for users west of Greenwich in the evening.

## Symptom
- The app runs with `APP_TIMEZONE=America/New_York`.
- After 19:00 New York time in winter (20:00 in summer, when New York is on daylight saving time), tasks due **today** appear as `overdue: true`. The dashboard's `overdue` count includes them too.
- In the morning everything looks correct, so the bug "comes and goes".
- `TaskServiceTest$TimeZones.overdueUsesConfiguredTimeZone` fails: the task is reported as overdue, and `countOverdue` is called with `2026-03-10` instead of `2026-03-09`.

## Apply
```bash
cd capstone
git apply debug-labs/04-overdue-timezone/break.patch
(cd backend && ./mvnw -B test -Dtest=TaskServiceTest)
```

## Hint
<details><summary>Show hint 1</summary>

"Today" is not a single global value. At 02:00 UTC on 10 March, what date is it in New York? Which zone does the code use to decide what "today" is, and which zone did the product owner mean?
</details>

<details><summary>Show hint 2</summary>

`LocalDate.now(clock)` uses the clock's zone. `LocalDate.ofInstant(instant, ZoneOffset.UTC)` doesn't.
</details>

## Debugging prompt (book style)
```
Context:
Spring Boot 3.3 task API. A task is overdue when dueDate (a LocalDate, DATE column) is before "today" and
status != DONE (spec FR-7). "Today" should be computed in the configured business time zone,
app.timezone / APP_TIMEZONE, which feeds a java.time.Clock bean. Timestamps (created_at) are stored as UTC.

Problem:
With APP_TIMEZONE=America/New_York, tasks due today are shown as overdue in the evening, and they look
correct in the morning. TaskServiceTest$TimeZones fails: at 2026-03-10T02:00Z (9 March in New York) a
task due 2026-03-09 is reported as overdue, and countOverdue receives 2026-03-10.

Here is the code:
[paste TaskService.java (today() and its callers), Task.isOverdue and ClockConfig.java]

Analyze and fix:
- Which time zone each value is in (Instant, LocalDate, DATE column, the Clock)
- Why the bug depends on the time of day
- Whether the database queries and the Java rule agree on "today"

Explain what was wrong, including why it passed on a developer machine set to UTC. Fix it, and add or
point to a test that pins the boundary (for example 23:59 and 00:00 local time).
```

## What a good fix looks like
- `today()` goes back to `LocalDate.now(clock)`, so the configured zone decides what "today" is. The Java rule (`Task.isOverdue`) and the SQL count (`countOverdue`) share **one** source of "today".
- The agent explains the difference between an *instant* (UTC is right for storage) and a *calendar date* (it needs a zone to mean anything).
- `TaskServiceTest` is green.

**Stretch:** ask the agent whether "today" should really be the *server's* business zone or *each user's* zone. What would change in the spec, the API (a `timezone` on the user or a header) and the tests if it were per user? Write the spec change first.
