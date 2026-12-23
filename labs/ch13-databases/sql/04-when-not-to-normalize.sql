-- Lab 13 / Step 4: When NOT to normalize
-- Book: "there are real consequences of overdoing normalization ... the
-- performance of running a query through multiple joins is slower than
-- retrieving from one table" and normalization "proliferates the number of
-- tables".
-- Typical answer in practice: keep the OLTP tables normalized (3NF) and add a
-- DENORMALIZED read model for reporting, refreshed on a schedule.
SET search_path = norm;
DROP MATERIALIZED VIEW IF EXISTS task_report;

-- The weekly status report needs task + assignee + project + tags in one row.
-- Normalized, every report query repeats a 4-table join:
\echo '--- Normalized report query (4 tables, GROUP BY for tags)'
SELECT t.id, t.title, t.status, t.due_date, u.username, u.email, p.name AS project,
       string_agg(tt.tag, ',' ORDER BY tt.tag) AS tags
FROM task t
LEFT JOIN app_user u ON u.id = t.assignee_id
LEFT JOIN project  p ON p.code = t.project_code
LEFT JOIN task_tag tt ON tt.task_id = t.id
GROUP BY t.id, u.username, u.email, p.name
ORDER BY t.id;

-- Denormalized read model: one wide row per task, precomputed.
CREATE MATERIALIZED VIEW task_report AS
SELECT t.id AS task_id, t.title, t.status, t.due_date,
       (t.due_date < current_date AND t.status <> 'DONE') AS is_overdue,
       u.username AS assignee, u.email AS assignee_email,
       p.code AS project_code, p.name AS project_name,
       coalesce(array_agg(tt.tag ORDER BY tt.tag) FILTER (WHERE tt.tag IS NOT NULL), '{}') AS tags
FROM task t
LEFT JOIN app_user u ON u.id = t.assignee_id
LEFT JOIN project  p ON p.code = t.project_code
LEFT JOIN task_tag tt ON tt.task_id = t.id
GROUP BY t.id, u.username, u.email, p.code, p.name;
CREATE UNIQUE INDEX ON task_report (task_id);   -- allows REFRESH ... CONCURRENTLY

\echo '--- Report query against the denormalized view: no joins'
SELECT task_id, title, assignee, project_name, tags FROM task_report ORDER BY task_id;

\echo '--- Dashboard counts per project (like GET /api/tasks/summary, but per project)'
SELECT project_name,
       count(*) FILTER (WHERE status = 'TODO')        AS todo,
       count(*) FILTER (WHERE status = 'IN_PROGRESS') AS in_progress,
       count(*) FILTER (WHERE status = 'DONE')        AS done,
       count(*) FILTER (WHERE is_overdue)             AS overdue
FROM task_report GROUP BY project_name ORDER BY project_name NULLS LAST;

\echo '--- The price you pay: the copy goes STALE until refreshed'
UPDATE app_user SET email = 'bob.builder@example.com' WHERE username = 'bob';
SELECT DISTINCT assignee, assignee_email AS stale_email FROM task_report WHERE assignee = 'bob';
REFRESH MATERIALIZED VIEW CONCURRENTLY task_report;
SELECT DISTINCT assignee, assignee_email AS fresh_email FROM task_report WHERE assignee = 'bob';
