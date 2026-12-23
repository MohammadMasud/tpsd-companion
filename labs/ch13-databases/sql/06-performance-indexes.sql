-- Lab 13 / Step 6: Performance tuning with EXPLAIN ANALYZE and indexes
-- Book: "Performance Tuning" - design right first, then index the columns used
-- in the filter clause, write optimized SQL and LEARN TO READ THE EXECUTION
-- PLAN, use the database's own reports, then product-specific features
-- (partitioning, clustering; see 07).
-- Takes ~30-60 s to generate 1,000,000 tasks on a laptop.
\timing on
DROP SCHEMA IF EXISTS perf CASCADE;
CREATE SCHEMA perf;
SET search_path = perf;

-- Same shape as the capstone (spec section 6), WITHOUT the secondary indexes.
CREATE TABLE users (
  id         bigserial PRIMARY KEY,
  username   varchar(50) UNIQUE NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE tasks (
  id          bigserial PRIMARY KEY,
  user_id     bigint NOT NULL REFERENCES users(id),
  title       varchar(120) NOT NULL,
  description varchar(2000),
  status      varchar(20) NOT NULL,
  due_date    date,
  created_at  timestamptz NOT NULL,
  updated_at  timestamptz NOT NULL
);

SELECT setseed(0.42);   -- repeatable "random" data
INSERT INTO users (username)
SELECT 'user' || g FROM generate_series(1, 10000) AS g;

INSERT INTO tasks (user_id, title, description, status, due_date, created_at, updated_at)
SELECT 1 + (random() * 9999)::int,
       'Task #' || g,
       CASE WHEN random() < 0.5 THEN repeat('details ', (random() * 20)::int) END,
       (ARRAY['TODO', 'IN_PROGRESS', 'DONE'])[1 + floor(random() * 3)::int],
       DATE '2024-01-01' + (random() * 1095)::int,           -- 2024..2026
       now() - random() * interval '700 days',
       now()
FROM generate_series(1, 1000000) AS g;
ANALYZE users;
ANALYZE tasks;

SELECT count(*) AS tasks, pg_size_pretty(pg_total_relation_size('tasks')) AS table_size FROM tasks;

-- The capstone's hottest query: "GET /api/tasks?status=TODO&sort=dueDate,asc"
\echo '=== BEFORE indexes: list one user''s TODO tasks by due date  (expect Seq Scan / Parallel Seq Scan)'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT id, title, due_date FROM tasks
WHERE user_id = 4242 AND status = 'TODO'
ORDER BY due_date LIMIT 50;

\echo '=== BEFORE indexes: dashboard overdue count for one user'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT count(*) FROM tasks
WHERE user_id = 4242 AND status <> 'DONE' AND due_date < DATE '2026-01-01';

-- Indexes from the spec: (user_id, status) and (user_id, due_date).
-- Column order matters: equality columns first, then range / sort columns.
CREATE INDEX idx_tasks_user_status ON tasks (user_id, status);
CREATE INDEX idx_tasks_user_due    ON tasks (user_id, due_date);
ANALYZE tasks;

\echo '=== AFTER indexes: same list query  (expect Index Scan / Bitmap Index Scan)'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT id, title, due_date FROM tasks
WHERE user_id = 4242 AND status = 'TODO'
ORDER BY due_date LIMIT 50;

\echo '=== AFTER indexes: same overdue count'
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT count(*) FROM tasks
WHERE user_id = 4242 AND status <> 'DONE' AND due_date < DATE '2026-01-01';

-- Even better for the list query: one index that filters AND sorts,
-- so no separate Sort step is needed.
CREATE INDEX idx_tasks_user_status_due ON tasks (user_id, status, due_date);
ANALYZE tasks;
\echo '=== Composite (user_id, status, due_date): the planner now has a choice'
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, title, due_date FROM tasks
WHERE user_id = 4242 AND status = 'TODO'
ORDER BY due_date LIMIT 50;
\echo '--- With only ~30 matching rows, Bitmap scan + a tiny Sort may be cheapest. The planner picks by COST.'
\echo '--- Force the alternative to see an Index Scan that returns rows already ordered (no Sort node):'
SET enable_bitmapscan = off;
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, title, due_date FROM tasks
WHERE user_id = 4242 AND status = 'TODO'
ORDER BY due_date LIMIT 50;
RESET enable_bitmapscan;   -- never leave planner switches on in real code

\echo '=== A query an index CANNOT help: a function on the column hides it from the index'
EXPLAIN (ANALYZE, COSTS OFF)
SELECT count(*) FROM tasks WHERE lower(title) = 'task #77';
\echo '--- fix: an expression index'
CREATE INDEX idx_tasks_lower_title ON tasks (lower(title));
ANALYZE tasks;
EXPLAIN (ANALYZE, COSTS OFF)
SELECT count(*) FROM tasks WHERE lower(title) = 'task #77';

\echo '=== Indexes are not free: their size (they also slow down every INSERT/UPDATE)'
SELECT indexrelname AS index, pg_size_pretty(pg_relation_size(indexrelid)) AS size
FROM pg_stat_user_indexes WHERE relname = 'tasks' ORDER BY indexrelname;

-- "Clustering" (book): keep rows that are read together physically close.
-- PostgreSQL's CLUSTER rewrites the table once in index order (it is not
-- maintained automatically, unlike Oracle's table clusters).
\echo '=== CLUSTER tasks by (user_id, due_date): one user''s tasks now sit in few pages'
CLUSTER tasks USING idx_tasks_user_due;
ANALYZE tasks;
EXPLAIN (ANALYZE, BUFFERS, COSTS OFF)
SELECT id, title, due_date FROM tasks WHERE user_id = 4242 ORDER BY due_date;
