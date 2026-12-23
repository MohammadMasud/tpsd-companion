# ADR 0002: Flyway for schema migrations, with Hibernate `validate`

- **Status:** Accepted
- **Date:** 2026-12
- **Spec:** §6 Data model ("Migrations are managed with Flyway (`V1__init.sql`)") · **Book:** Ch 1 Phase 2 Backend Agent ("sample Flyway migration scripts"), "Agents and Skills" (*Generating database migrations*), Ch 13

## Context
The schema must be identical on developer laptops (Compose), in CI (Testcontainers) and on RDS. AI agents generate code quickly, and if Hibernate is allowed to auto-create tables, the schema silently follows whatever the entities happen to be. Schema changes need review, versioning and repeatability.

## Decision
- **Flyway** owns the schema. Migrations are plain SQL in `backend/src/main/resources/db/migration/` named `V{n}__description.sql`, starting with `V1__init.sql`, which matches spec §6.
- `spring.jpa.hibernate.ddl-auto=validate`: Hibernate checks that the entities match the schema and fails at startup if they don't.
- Applied migrations are **immutable**. Every change is a new version (see the `write-flyway-migration` skill).
- Integration tests run all migrations against real PostgreSQL 16 through Testcontainers.

## Consequences
- ✅ The schema history is reviewable in pull requests and reproducible in every environment.
- ✅ Entity and schema drift fails fast, at startup or in CI, instead of in production.
- ⚠️ Developers (and agents) must write SQL and keep the entities in sync by hand.
- ⚠️ Flyway Community has no automatic undo. Rollbacks are forward fixes, with manual reverse SQL documented in the migration.

## Alternatives considered
- **`ddl-auto=update`:** zero effort, but unreviewed, not repeatable, and it can't do data migrations. Rejected.
- **Liquibase:** equally capable (XML, YAML or SQL changelogs, rollbacks). Flyway's plain-SQL model is simpler to teach and review.
- **Manual SQL scripts:** these lose version tracking, and environments drift.
