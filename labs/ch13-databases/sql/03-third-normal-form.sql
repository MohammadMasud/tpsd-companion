-- Lab 13 / Step 3: Third Normal Form (3NF)
-- Book: "all values of a row are fully dependent upon the primary key. At this
-- level, the update anomaly is completely alleviated and data integrity is
-- guaranteed." In practice: no non-key column depends on another non-key column.
-- The result is close to the capstone's real schema (spec section 6).
SET search_path = norm;
DROP TABLE IF EXISTS task_tag, task, project, app_user CASCADE;

CREATE TABLE app_user (
  id        serial PRIMARY KEY,
  username  varchar(50) UNIQUE NOT NULL,
  email     text UNIQUE NOT NULL,
  manager_id int REFERENCES app_user(id)          -- used by the self-join in 05
);
CREATE TABLE project (
  code        varchar(10) PRIMARY KEY,
  name        text NOT NULL,
  owner_email text NOT NULL
);
CREATE TABLE task (
  id          int PRIMARY KEY,
  title       varchar(120) NOT NULL,
  status      varchar(20) NOT NULL DEFAULT 'TODO'
              CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),
  due_date    date,
  assignee_id int REFERENCES app_user(id),
  project_code varchar(10) REFERENCES project(code),
  depends_on  int REFERENCES task(id)              -- used by the self-join in 05
);
CREATE TABLE task_tag (
  task_id int  REFERENCES task(id) ON DELETE CASCADE,
  tag     text NOT NULL,
  PRIMARY KEY (task_id, tag)
);

-- Clean the data while migrating: one email per user (fix the typo on purpose).
INSERT INTO app_user (username, email)
SELECT assignee_username, min(assignee_email) FILTER (WHERE assignee_email NOT LIKE '%exmaple%')
FROM task_2nf GROUP BY assignee_username;
INSERT INTO app_user (username, email) VALUES ('dana', 'dana@example.com');  -- user with no tasks
UPDATE app_user SET manager_id = (SELECT id FROM app_user WHERE username = 'alice')
WHERE username IN ('bob', 'chen');

INSERT INTO project SELECT DISTINCT project_code, project_name, project_owner_email FROM task_2nf;
INSERT INTO project VALUES ('MOB', 'Mobile App', 'olivia@example.com');  -- insert anomaly gone

INSERT INTO task (id, title, status, due_date, assignee_id, project_code)
SELECT t.task_id, t.title, t.status, t.due_date, u.id, t.project_code
FROM task_2nf t JOIN app_user u ON u.username = t.assignee_username;
INSERT INTO task (id, title, status, due_date, assignee_id, project_code)
VALUES (7, 'Unassigned spike: push notifications', 'TODO', '2026-03-01', NULL, NULL);
UPDATE task SET depends_on = 2 WHERE id = 3;   -- list endpoint needs the JWT filter
UPDATE task SET depends_on = 3 WHERE id = 4;

INSERT INTO task_tag SELECT task_id, tag FROM task_tag_2nf;

\echo '--- 3NF: alice''s email lives in exactly one row. Update it once, everywhere is correct.'
UPDATE app_user SET email = 'alice.liddell@example.com' WHERE username = 'alice';
SELECT t.id, t.title, u.username, u.email
FROM task t JOIN app_user u ON u.id = t.assignee_id
WHERE u.username = 'alice' ORDER BY t.id;

\echo '--- Delete anomaly gone: delete task 5, project OPS and user chen survive'
DELETE FROM task WHERE id = 5;
SELECT (SELECT count(*) FROM project WHERE code = 'OPS') AS ops_project_rows,
       (SELECT count(*) FROM app_user WHERE username = 'chen') AS chen_rows;
