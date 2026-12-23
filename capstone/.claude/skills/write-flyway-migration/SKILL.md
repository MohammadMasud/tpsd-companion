---
name: write-flyway-migration
description: Write a safe, additive PostgreSQL Flyway migration (V{n}__description.sql) for a schema change, with constraints, indexes, backfill and rollback notes, plus the matching JPA entity change. Use whenever the data model changes.
---

# Skill: write a Flyway migration

> Book: Ch 1, "Agents and Skills": *Generating database migrations*. Phase 2 Backend Agent: "sample Flyway migration scripts". See also Ch 13 (databases).

## Steps
1. **Find the next version.** List `backend/src/main/resources/db/migration/` and take the highest `V{n}`, so the new file is `V{n+1}__snake_case_description.sql`. **Never edit an applied migration** (Flyway checksums will fail, and other environments will drift).
2. **Check the spec.** The change must match `specs/01-product-spec.md` §6. If it doesn't, update the spec first.
3. **Write additive SQL.**
   - A new column on an existing table should be `NULL`able, or have a `DEFAULT`, so that existing rows and the running app don't break.
   - For a `NOT NULL` column: add it as nullable → backfill with `UPDATE` → `ALTER ... SET NOT NULL`, each in a separate statement.
   - Name constraints explicitly: `fk_tasks_user`, `uq_users_username`, `ck_tasks_status`.
   - Add indexes for new filter and sort paths (`CREATE INDEX idx_tasks_user_priority ON tasks(user_id, priority);`).
   - Use `TIMESTAMPTZ` for instants and `DATE` for calendar dates, to match the existing schema.
4. **Destructive changes** (dropping or renaming a column) need two releases: (1) add the new column and write to both, (2) drop the old one later. Document this.
5. **Update the JPA entity** (`@Column(name=..., length=..., nullable=...)`) so it matches exactly. Keep `spring.jpa.hibernate.ddl-auto=validate` so that a mismatch fails fast.
6. **Test it.** Run `mvn -B verify`. The Testcontainers tests apply all migrations against a real Postgres 16. Add a repository test that uses the new column.
7. **Write the rollback notes.** Flyway Community has no automatic undo, so put the manual reverse SQL in a comment.

## Output format
```sql
-- V{n}__add_task_priority.sql
-- Spec: FR-x (link). Purpose: ...
-- Rollback (manual): ALTER TABLE tasks DROP COLUMN priority;
ALTER TABLE tasks ADD COLUMN priority VARCHAR(10) NOT NULL DEFAULT 'MEDIUM';
ALTER TABLE tasks ADD CONSTRAINT ck_tasks_priority CHECK (priority IN ('LOW','MEDIUM','HIGH'));
CREATE INDEX idx_tasks_user_priority ON tasks(user_id, priority);
```
Then give the entity diff, the DTO and OpenAPI impact, and the test you added.
