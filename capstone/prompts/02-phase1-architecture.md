# Phase 1: Architecture

**Agent:** `architect` · **Skill:** `design-rest-endpoint` · **Output:** `docs/architecture.md`, `docs/adr/*.md` · **Tag:** `phase-1-architecture`

> Source: Ch 1, Step 1 "System Design Using AI" (architecture prompt) and Phase 2 "Architect Agent". Adapted to this spec.
> *What you learn: thinking like an architect, understanding system boundaries, translating requirements into structure.*

## Prompt from the book (adapted)
```
Act as a senior software architect.

Design a scalable task management system with the following requirements:
- Users can create, update, and delete tasks
- Tasks have title, description, status, due date
- Multi-user support with authentication
- REST API backend (Spring Boot + PostgreSQL)
- Frontend (React + TypeScript)
- Deployment on AWS (EC2, RDS, S3, CloudFront)

Provide:
1. High-level architecture diagram (textual)
2. API design (endpoints)
3. Database schema
4. Folder structure for frontend and backend
5. Security considerations
```
And the Phase 2 Architect Agent follow-up:
```
Using the Task Manager specification, design the application architecture.
Provide:
- system components
- frontend-backend interaction
- authentication flow
- database entity relationships
- deployment topology for AWS
- risks and tradeoffs
Keep the design practical for a small production-grade application.
```

## Stronger version
```
Role: senior software architect (act as agents/architect.md).
Context: read specs/01-product-spec.md and specs/02-openapi.yaml. They are binding; do not change the API.
Do NOT write application code.

Produce docs/architecture.md containing:
1. C4 Level 1 (context) and Level 2 (container) diagrams in Mermaid.
2. Request + JWT auth flow as a Mermaid sequenceDiagram (register → login → call /api/tasks with Bearer → 401 path).
3. Backend package structure (controller/service/repository/dto/domain/security/config/exception) and
   frontend structure (pages/components/hooks/services/types) with one sentence per folder.
4. Entity relationships (User 1—* Task) and how ownership is enforced (which layer, which query).
5. AWS topology: VPC (public/private subnets), EC2 backend container, RDS Postgres (private), S3 + CloudFront (OAC) for the SPA,
   SSM Parameter Store for secrets. Include how /api reaches the backend in prod.
6. Risks & trade-offs table (risk, likelihood, impact, mitigation) — at least: JWT in localStorage (XSS), single EC2 (availability),
   CORS misconfig, migration drift, cost.
Also write one ADR per significant decision in docs/adr/NNNN-title.md (Context, Decision, Consequences, Alternatives considered):
stateless JWT, Flyway, monorepo, S3+CloudFront for the SPA.
Finish with: open questions for me.
```

## What to check in the output
- [ ] Every container in the diagram maps back to a requirement. Delete anything that doesn't (Redis, Kafka, Kubernetes).
- [ ] The auth flow shows **where** the token is validated (a filter, before the controller) and what happens when it expires.
- [ ] Ownership is enforced in the **service and repository** layers, not only in the UI.
- [ ] RDS is in private subnets. The backend is the only thing that can reach port 5432.
- [ ] The ADRs list *alternatives considered*. An ADR with no alternatives is not a decision.
- [ ] Compare with this repo's [`docs/architecture.md`](../docs/architecture.md) and [`docs/adr/`](../docs/adr/).

```bash
git add docs && git commit -m "Phase 1: architecture + ADRs" && git tag phase-1-architecture
```
