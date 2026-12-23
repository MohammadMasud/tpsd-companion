# Lab 13: Databases (normalization, joins, tuning, partitioning, NoSQL, CAP and BASE)

## Book chapter and sections
**Chapter 13: Database Concept** (pp. 186–199): *NoSQL Database Concept* (*BASE*, *CAP*), *Relational Database Management Systems*, *Normalization* (1st, 2nd and 3rd Normal Form), *When not to normalize*, *Oracle Table Join*, *Performance Tuning*, *Table Partitioning* and *Clustering*. The **MongoDB** part also draws on Chapter 14's *NoSQL Database* and *MongoDB* sections.

The book uses Oracle for its examples. This lab uses **PostgreSQL 16** (the capstone's database) and **MongoDB 7**. The concepts carry over directly, and the lab notes where Postgres differs.

## Learning goals
- Recognize update, insert and delete anomalies, and remove them step by step: unnormalized, then 1NF, 2NF and 3NF
- Decide **when not to normalize**, and build a denormalized reporting model safely
- Write and explain inner, left, right, full outer, cross and self joins (plus the anti-join)
- Read `EXPLAIN ANALYZE` plans, and show the effect of the right index on 1,000,000 rows
- Range-partition a table by `due_date`, and show **partition pruning** and cheap archiving
- Model the same data as **documents** in MongoDB, and see BASE and CAP happen on a real replica set

## Prerequisites
- Docker with Docker Compose v2 (`docker compose version`)
- About 1.5 GB of free RAM for Postgres and Mongo, plus about 1 GB more for the optional 3-node replica set
- Port 5433 (Postgres) and 27018 (Mongo) free on localhost. They're chosen so they don't clash with the capstone

## How to run
```bash
cd labs/ch13-databases
docker compose up -d postgres mongo

./run.sh 00-unnormalized.sql        # run one step...
./run.sh all                        # ...or 00 -> 07 in order (06 and 07 take a few minutes)
./run.sh psql                       # interactive psql (\dt norm.*, \d+ perf.tasks, ...)

docker compose exec -T mongo mongosh --quiet /mongo/01-document-model.js
./mongo/rs-demo.sh                  # optional: 3-node replica set, BASE and CAP demo

docker compose --profile replica down -v   # remove everything, including data volumes
```
You can also connect any SQL client to `postgresql://lab:lab@localhost:5433/tasks` and any Mongo client to `mongodb://localhost:27018`.

| Step | File | Book section | What you'll see |
|---|---|---|---|
| 0 | `sql/00-unnormalized.sql` | Normalization | a spreadsheet import with a comma-separated `tags` column. Alice ends up with two emails |
| 1 | `sql/01-first-normal-form.sql` | 1st Normal Form | atomic tags, composite key `(task_id, tag)`, and redundancy that **gets worse** |
| 2 | `sql/02-second-normal-form.sql` | 2nd Normal Form | partial dependencies on `task_id` removed |
| 3 | `sql/03-third-normal-form.sql` | 3rd Normal Form | `app_user`, `project`, `task` and `task_tag`. One update fixes an email everywhere, and the anomalies are gone |
| 4 | `sql/04-when-not-to-normalize.sql` | When not to normalize | a materialized view for reporting, and the staleness you pay for it |
| 5 | `sql/05-joins.sql` | Oracle Table Join | every join type on data built to show the differences (unassigned task, user with no tasks, empty project) |
| 6 | `sql/06-performance-indexes.sql` | Performance Tuning, Clustering | 1M tasks from `generate_series`. Seq Scan (~200 ms) becomes Index Scan (~2 ms). Expression index, `CLUSTER` |
| 7 | `sql/07-partitioning.sql` | Table Partitioning | quarterly range partitions, pruning to one partition, `DETACH` to archive |
| M1 | `mongo/01-document-model.js` | NoSQL / MongoDB | embedded vs referenced models, `$jsonSchema`, an index with `explain`, aggregation, `$lookup` |
| M2 | `mongo/rs-demo.sh` | BASE, CAP | stale reads on a delayed secondary, then eventual consistency. A "partition" makes `w:majority` time out while `w:1` stays available |

> A note on the book's wording. The book summarizes 1NF as "no repeated rows". The full textbook definition also requires **atomic values** (no lists in a column) and no repeating groups, which is what step 1 fixes. The book writes CAP's P as "Partition Aware". The standard term is **partition tolerance**: the system keeps working when the network splits.

Timings vary a lot between machines. On a loaded laptop, step 6 can take several minutes to generate the data. Compare the **plan shapes** and the **ratio** between before and after, not the absolute milliseconds.

## Exercises

### 1. Name the anomaly
Run step 0. For each of the three anomalies (update, insert, delete), write the exact SQL statement that triggers it against `task_tracking_raw`.
**Acceptance criteria:** three statements, each with one sentence on what goes wrong. You can point to the line in step 3 where that anomaly becomes impossible.

### 2. Normalize a new requirement
Product wants **task comments** (author, text, created_at) and **multiple assignees** per task. Extend the 3NF schema in a new file, `sql/08-my-extension.sql`.
**Acceptance criteria:** every table has a primary key, there are no lists in columns, and no non-key column depends on another non-key column. Foreign keys have `ON DELETE` behavior you can justify. `./run.sh 08-my-extension.sql` runs cleanly after 03.

### 3. When NOT to normalize
The dashboard (`GET /api/tasks/summary`, spec US-6) runs 50 times a second, and the counts may be up to one minute stale. Design the denormalized read model: a materialized view refreshed every minute, a summary table maintained by triggers, or a cache in the API.
**Acceptance criteria:** a comparison table of the three options (staleness, write cost, complexity, failure modes), an implementation of your choice in SQL, and a sentence that cites the book's two costs of over-normalization.

### 4. Joins
Using the step 3 schema, write queries for these:
1. every project with the number of **open** tasks, including projects with zero
2. users who have **no overdue** tasks (use an anti-join)
3. pairs of tasks in the same project with the same due date (use a self join, and list each pair once)
**Acceptance criteria:** each query returns the right rows on the lab data (check them by hand), and you can say which join type each one needs and why.

### 5. Read the plan
After step 6, take the capstone query `GET /api/tasks?status=DONE&sort=createdAt,desc` for one user. Run `EXPLAIN (ANALYZE, BUFFERS)` and design the best index for it.
**Acceptance criteria:** the before and after plans are pasted with the key nodes highlighted (Seq Scan, Bitmap Heap Scan, Index Scan, Sort). Explain why the column order in your index matters, and what the new index costs (size, and slower writes).

### 6. Partitioning trade-offs
1. Run a query on `tasks_part` that filters by `user_id` only. How many partitions are scanned?
2. Would you partition the capstone `tasks` table at 1,000 tasks per user and 10,000 users? Use the book's three reasons for partitioning in your answer.
**Acceptance criteria:** the plan output for (1). For (2), a yes or no with arithmetic (row counts, size), and an alternative if no (for example, indexes only).

### 7. Documents vs tables (MongoDB)
Run M1. Then model **comments** in Mongo twice: embedded in the task document, and in their own collection.
**Acceptance criteria:** for each model, give one query it makes easy and one it makes hard, and name the threshold (comment count or document size) at which you would switch.

### 8. See CAP and BASE
Run `./mongo/rs-demo.sh`. Then change the delay from 10 to 30 seconds and run it again.
**Acceptance criteria:** you can explain each line of output in terms of **B**asically available, **S**oft state and **E**ventually consistent, and say which CAP choice `w:1` and `w:"majority"` represent. Which write concern would you choose for the capstone's "create task", and why? (Hint: the book says to "make sure that the use cases … are acceptable by these NoSQL principles".)

## Use your agent
1. *"Here is my unnormalized table (paste step 0). Walk me to 3NF one normal form at a time. At each step, name the dependency you're removing. Don't jump straight to the final schema."*
2. *"Explain this EXPLAIN ANALYZE output to a junior developer: what each node does, where the time goes, and what single index would help most. (paste plan)"*
3. *"Write a PostgreSQL migration (Flyway V2) that adds the indexes from spec section 6 without locking the tasks table for writes in production."* (Look for `CREATE INDEX CONCURRENTLY`, which can't run inside a transaction.)
4. *"Model the Task Manager in MongoDB for a read-heavy dashboard. Give two alternatives and the trade-offs, including what happens at 10,000 tasks per user."*

## Review the agent's output
- [ ] Did it actually run the SQL? Ask it to show the output, or run it yourself with `./run.sh`. Plausible SQL can still be wrong.
- [ ] Does its "3NF" design still hide a transitive dependency (for example `project_owner_email` on `task`)?
- [ ] Did it propose an index for **every** column? Each index slows writes and uses disk. Check `pg_stat_user_indexes` for unused ones.
- [ ] Did it use `SELECT *`, functions on indexed columns, or `OFFSET` pagination on large tables without saying what that costs?
- [ ] Did it suggest planner switches (`enable_seqscan = off`) or hints as a fix in application code? Those are diagnostic tools only.
- [ ] For migrations: are they reversible? Do they lock large tables? Are they safe to run while the app is serving traffic?
- [ ] For MongoDB: did it pick a NoSQL design for strongly transactional data "to look cool"? Chapter 18 calls this out.

## Reflection questions
1. The book says the first tuning step is to "make sure the database is designed using the right normalization", because "no amount of tune-up would help" a bad design. Where did you see that in this lab?
2. Step 4 traded freshness for speed. Name a feature in the capstone where stale data is acceptable, and one where it is not.
3. Why does a function on an indexed column (`lower(title)`) defeat a plain index?
4. In the replica-set demo, the `w:"majority"` write "failed", yet the document exists on the primary. What must the application do with that uncertainty?
5. The book recommends learning the fundamentals (transactions, consistency, fault tolerance) under every product. Which fundamental from this lab will matter most in your first job?
