-- Lab 13 / Step 0: one big spreadsheet-style table.
-- Book: Chapter 13, "Normalization" - the goals are to avoid redundancy and
-- duplication, enforce data integrity, and avoid update anomalies.
-- Run: ./run.sh 00-unnormalized.sql
DROP SCHEMA IF EXISTS norm CASCADE;
CREATE SCHEMA norm;
SET search_path = norm;

-- A team tracked tasks in a spreadsheet and imported it "as is".
CREATE TABLE task_tracking_raw (
  task_id             int,
  title               text,
  status              text,
  due_date            date,
  assignee_username   text,
  assignee_email      text,
  project_code        text,
  project_name        text,
  project_owner_email text,
  tags                text      -- comma-separated list: a repeating group
);

INSERT INTO task_tracking_raw VALUES
 (1, 'Design login page',       'DONE',        '2026-01-10', 'alice', 'alice@example.com',  'WEB', 'Web App',     'olivia@example.com', 'ui,auth'),
 (2, 'Implement JWT filter',    'IN_PROGRESS', '2026-01-20', 'bob',   'bob@example.com',    'API', 'Backend API', 'oscar@example.com',  'auth,security,backend'),
 (3, 'Task list endpoint',      'TODO',        '2026-01-25', 'bob',   'bob@example.com',    'API', 'Backend API', 'oscar@example.com',  'backend'),
 (4, 'Dashboard counts',        'TODO',        '2026-02-01', 'alice', 'alice@example.com',  'WEB', 'Web App',     'olivia@example.com', 'ui'),
 (5, 'Terraform RDS module',    'TODO',        '2026-02-05', 'chen',  'chen@example.com',   'OPS', 'Platform',    'oscar@example.com',  'infra,aws'),
 (6, 'Overdue highlight',       'TODO',        NULL,         'alice', 'alice@exmaple.com',  'WEB', 'Web App',     'olivia@example.com', 'ui');
--                                                                    ^^^^^^^^^^^^^^^^^^ a typo already crept in

\echo '--- Update anomaly: alice has two different emails now (which one is right?)'
SELECT DISTINCT assignee_username, assignee_email FROM task_tracking_raw WHERE assignee_username = 'alice';

\echo '--- Querying a repeating group is awkward and error-prone: tasks tagged "auth"'
SELECT task_id, title FROM task_tracking_raw WHERE tags LIKE '%auth%';   -- would also match "author"!

\echo '--- Insert anomaly: we cannot record a new project "MOB / Mobile App" until it has a task.'
\echo '--- Delete anomaly: deleting chen''s only task (5) also deletes the only record of project OPS and of chen.'
