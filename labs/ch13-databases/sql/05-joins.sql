-- Lab 13 / Step 5: Table joins
-- Book: "Oracle Table Join" - Cartesian (cross), inner, outer (full, left,
-- right) and self join. The same SQL works in PostgreSQL.
-- Data (after 03): users alice, bob, chen, dana (dana has no tasks);
-- task 7 has no assignee; project MOB has no tasks; task 5 was deleted.
SET search_path = norm;

\echo '=== INNER JOIN: only tasks that HAVE an assignee (task 7 and dana disappear)'
SELECT t.id, t.title, u.username
FROM task t INNER JOIN app_user u ON u.id = t.assignee_id
ORDER BY t.id;

\echo '=== LEFT OUTER JOIN: every task, assignee if any (task 7 shows NULL)'
SELECT t.id, t.title, u.username
FROM task t LEFT JOIN app_user u ON u.id = t.assignee_id
ORDER BY t.id;

\echo '=== RIGHT OUTER JOIN: every user, tasks if any (dana and chen show NULL task)'
SELECT u.username, t.id AS task_id, t.title
FROM task t RIGHT JOIN app_user u ON u.id = t.assignee_id
ORDER BY u.username, t.id;

\echo '=== FULL OUTER JOIN: unassigned tasks AND users without tasks'
SELECT u.username, t.id AS task_id, t.title
FROM task t FULL OUTER JOIN app_user u ON u.id = t.assignee_id
WHERE t.id IS NULL OR u.id IS NULL;

\echo '=== CROSS JOIN (Cartesian product): every user x every status = 4 x 3 rows'
SELECT u.username, s.status
FROM app_user u CROSS JOIN (VALUES ('TODO'), ('IN_PROGRESS'), ('DONE')) AS s(status)
ORDER BY u.username, s.status;

\echo '=== A useful CROSS JOIN: per-user counts INCLUDING zeros (a dashboard needs zeros)'
SELECT u.username, s.status, count(t.id) AS n
FROM app_user u
CROSS JOIN (VALUES ('TODO'), ('IN_PROGRESS'), ('DONE')) AS s(status)
LEFT JOIN task t ON t.assignee_id = u.id AND t.status = s.status
GROUP BY u.username, s.status
ORDER BY u.username, s.status;

\echo '=== SELF JOIN #1: who reports to whom (app_user joined to itself)'
SELECT e.username AS employee, m.username AS manager
FROM app_user e LEFT JOIN app_user m ON m.id = e.manager_id
ORDER BY e.username;

\echo '=== SELF JOIN #2: blocked tasks - a task whose dependency is not DONE'
SELECT t.id, t.title, d.id AS blocked_by, d.title AS blocker, d.status AS blocker_status
FROM task t JOIN task d ON d.id = t.depends_on
WHERE d.status <> 'DONE'
ORDER BY t.id;

\echo '=== ANTI JOIN: projects with no tasks (NOT EXISTS is usually clearest)'
SELECT p.code, p.name FROM project p
WHERE NOT EXISTS (SELECT 1 FROM task t WHERE t.project_code = p.code)
ORDER BY p.code;
