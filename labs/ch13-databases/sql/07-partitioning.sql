-- Lab 13 / Step 7: Range partitioning by due_date, with partition pruning
-- Book: "Table Partitioning" - partition when data grows into millions of
-- rows, when usage follows predefined buckets (e.g. data of one month is
-- used together), and when archiving/purging is done per bucket. Partitions
-- can be list, range or hash.
-- Requires 06 (copies perf.tasks). Takes ~30 s.
\timing on
SET search_path = perf;
DROP TABLE IF EXISTS tasks_part CASCADE;

CREATE TABLE tasks_part (
  id          bigint NOT NULL,
  user_id     bigint NOT NULL,
  title       varchar(120) NOT NULL,
  status      varchar(20) NOT NULL,
  due_date    date NOT NULL,
  created_at  timestamptz NOT NULL,
  PRIMARY KEY (id, due_date)            -- the partition key must be part of the PK
) PARTITION BY RANGE (due_date);

-- One partition per quarter, generated rather than typed by hand.
DO $$
DECLARE q date := DATE '2024-01-01';
BEGIN
  WHILE q < DATE '2027-01-01' LOOP
    EXECUTE format('CREATE TABLE tasks_%s PARTITION OF tasks_part FOR VALUES FROM (%L) TO (%L)',
                   to_char(q, 'YYYY"q"Q'), q, q + interval '3 months');
    q := q + interval '3 months';
  END LOOP;
END $$;
CREATE TABLE tasks_default PARTITION OF tasks_part DEFAULT;   -- safety net for odd dates

INSERT INTO tasks_part (id, user_id, title, status, due_date, created_at)
SELECT id, user_id, title, status, due_date, created_at FROM tasks WHERE due_date IS NOT NULL;
CREATE INDEX ON tasks_part (user_id, due_date);   -- creates one index per partition
ANALYZE tasks_part;

\echo '=== Rows per partition'
SELECT tableoid::regclass AS partition, count(*) FROM tasks_part GROUP BY 1 ORDER BY 1;

\echo '=== Partition PRUNING: a one-month query touches ONE partition (look for tasks_2026q1 only)'
EXPLAIN (ANALYZE, COSTS OFF)
SELECT status, count(*) FROM tasks_part
WHERE due_date >= DATE '2026-02-01' AND due_date < DATE '2026-03-01'
GROUP BY status;

\echo '=== Same query on the unpartitioned table scans everything (or a big index range)'
EXPLAIN (ANALYZE, COSTS OFF)
SELECT status, count(*) FROM tasks
WHERE due_date >= DATE '2026-02-01' AND due_date < DATE '2026-03-01'
GROUP BY status;

\echo '=== No pruning when the filter does not use the partition key -> every partition is scanned'
EXPLAIN (COSTS OFF)
SELECT count(*) FROM tasks_part WHERE status = 'TODO';

\echo '=== Manageability: archive 2024 Q1 in milliseconds instead of DELETE-ing ~80k rows'
ALTER TABLE tasks_part DETACH PARTITION tasks_2024q1;
ALTER TABLE tasks_2024q1 RENAME TO archived_tasks_2024q1;
SELECT count(*) AS rows_still_in_partitioned_table FROM tasks_part;
SELECT count(*) AS rows_in_archive_table FROM archived_tasks_2024q1;
