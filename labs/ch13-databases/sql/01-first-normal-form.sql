-- Lab 13 / Step 1: First Normal Form (1NF)
-- Book: "1st Normal Form ... no repeated rows in the table."
-- Textbook definition (worth knowing for interviews): every column holds one
-- atomic value (no lists like 'ui,auth'), there are no repeating groups, and
-- every row is uniquely identified by a key (so no duplicate rows).
SET search_path = norm;
DROP TABLE IF EXISTS task_1nf;

-- One row per (task, tag). The key becomes the composite (task_id, tag).
CREATE TABLE task_1nf (
  task_id             int  NOT NULL,
  tag                 text NOT NULL,
  title               text NOT NULL,
  status              text NOT NULL,
  due_date            date,
  assignee_username   text,
  assignee_email      text,
  project_code        text,
  project_name        text,
  project_owner_email text,
  PRIMARY KEY (task_id, tag)
);

INSERT INTO task_1nf
SELECT r.task_id, trim(t.tag), r.title, r.status, r.due_date, r.assignee_username,
       r.assignee_email, r.project_code, r.project_name, r.project_owner_email
FROM task_tracking_raw r
CROSS JOIN LATERAL unnest(string_to_array(r.tags, ',')) AS t(tag);

\echo '--- 1NF: tags are atomic, so exact matching works'
SELECT task_id, title FROM task_1nf WHERE tag = 'auth' ORDER BY task_id;

\echo '--- ...but redundancy got WORSE: task 2 title/status/assignee repeated per tag'
SELECT task_id, tag, title, status, assignee_email FROM task_1nf WHERE task_id = 2;
