-- Lab 13 / Step 2: Second Normal Form (2NF)
-- Book: "all the non-key values of the row are fully dependent on the primary
-- key ... the tables don't have values that are partially dependent on the
-- part of the key column(s)."
-- In task_1nf the key is (task_id, tag), but title, status, due_date,
-- assignee_* and project_* depend on task_id ALONE -> partial dependency.
SET search_path = norm;
DROP TABLE IF EXISTS task_tag_2nf, task_2nf;

CREATE TABLE task_2nf (
  task_id             int PRIMARY KEY,
  title               text NOT NULL,
  status              text NOT NULL,
  due_date            date,
  assignee_username   text,
  assignee_email      text,
  project_code        text,
  project_name        text,
  project_owner_email text
);
CREATE TABLE task_tag_2nf (
  task_id int  NOT NULL REFERENCES task_2nf(task_id) ON DELETE CASCADE,
  tag     text NOT NULL,
  PRIMARY KEY (task_id, tag)
);

INSERT INTO task_2nf
SELECT DISTINCT task_id, title, status, due_date, assignee_username, assignee_email,
       project_code, project_name, project_owner_email
FROM task_1nf;
INSERT INTO task_tag_2nf SELECT task_id, tag FROM task_1nf;

\echo '--- 2NF: each task fact is stored once'
SELECT task_id, title, status FROM task_2nf ORDER BY task_id;

\echo '--- Remaining problem: assignee_email depends on assignee_username, and'
\echo '--- project_name depends on project_code -> transitive dependencies (3NF fixes these).'
SELECT assignee_username, count(DISTINCT assignee_email) AS emails_stored
FROM task_2nf GROUP BY assignee_username ORDER BY 1;
