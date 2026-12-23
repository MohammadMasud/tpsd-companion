# Task Manager: architecture

> Produced in **Phase 1** by the `architect` agent from [`../specs/01-product-spec.md`](../specs/01-product-spec.md) and [`../specs/02-openapi.yaml`](../specs/02-openapi.yaml), then reviewed by a human.
> Book: Ch 1, Step 1 "System Design Using AI" and Phase 2 "Architect Agent" (*system components, frontend-backend interaction, authentication flow, entity relationships, deployment topology, risks and trade-offs*). See also Ch 11 (design patterns and UML).

## 1. System context (C4 level 1)
```mermaid
flowchart LR
    user(["👤 User<br/>(person)"])
    tm["<b>Task Manager</b><br/>[software system]<br/>Lets individuals register, log in and<br/>manage their own tasks"]
    gh["GitHub Actions<br/>[external system]<br/>CI / optional CD"]
    aws["AWS<br/>[external system]<br/>Hosting"]

    user -- "Uses (HTTPS, browser)" --> tm
    gh -- "Builds, tests, deploys" --> tm
    tm -- "Runs on" --> aws
```

## 2. Containers (C4 level 2)
```mermaid
flowchart TB
    user(["👤 User"])
    subgraph tm["Task Manager"]
        spa["<b>Single-Page App</b><br/>[React 18, TypeScript, Vite, MUI]<br/>Login, register, dashboard, task list and forms"]
        web["<b>Web server / CDN</b><br/>[nginx locally · CloudFront on AWS]<br/>Serves static SPA, proxies /api/*"]
        api["<b>REST API</b><br/>[Java 21, Spring Boot 3.3]<br/>Auth (JWT), task CRUD, summary,<br/>validation, error mapping"]
        db[("<b>Database</b><br/>[PostgreSQL 16]<br/>users, tasks<br/>schema by Flyway")]
    end
    user -- "HTTPS" --> web
    web -- "serves" --> spa
    spa -- "JSON/HTTPS /api/* + Bearer JWT" --> web
    web -- "HTTP :8080 /api/*" --> api
    api -- "JDBC :5432" --> db
```

| Container | Responsibility | Key technology | Source |
|---|---|---|---|
| SPA | UI, client-side validation, token storage, routing | React, TS, Axios, React Router, MUI | `frontend/` |
| Web server / CDN | Static hosting, `/api` reverse proxy, TLS (AWS), security headers | nginx (`frontend/Dockerfile`), CloudFront | `frontend/`, `infra/terraform/frontend.tf` |
| REST API | Business rules, auth, ownership, persistence | Spring Web, Security, Data JPA, Validation, Actuator, jjwt | `backend/` |
| Database | Durable storage | PostgreSQL 16, Flyway | `backend/src/main/resources/db/migration/` |

### Backend components (C4 level 3, simplified)
```mermaid
flowchart LR
    f["JwtAuthenticationFilter"] --> ctl["AuthController<br/>TaskController"]
    ctl --> svc["AuthService<br/>TaskService"]
    svc --> repo["UserRepository<br/>TaskRepository"]
    repo --> db[(PostgreSQL)]
    ctl -. errors .-> adv["GlobalExceptionHandler<br/>(@RestControllerAdvice → NFR-2 shape)"]
    svc --> jwt["JwtService"]
```
**Layering rule:** controller → service → repository. Controllers are thin. Services own the business rules (ownership, overdue, defaults). Repositories always scope by `userId`.

## 3. Request and authentication flow
```mermaid
sequenceDiagram
    autonumber
    actor U as User
    participant S as SPA (React)
    participant W as nginx / CloudFront
    participant F as JwtAuthenticationFilter
    participant C as Controller
    participant SV as Service
    participant DB as PostgreSQL

    U->>S: enter username + password
    S->>W: POST /api/auth/login {username, password}
    W->>C: forward (public path, filter passes through)
    C->>SV: authenticate
    SV->>DB: SELECT user by username
    SV->>SV: BCrypt.matches(password, hash)
    alt valid
        SV-->>C: JWT (HS256, sub=userId/username, exp=now+60m)
        C-->>S: 200 {token, tokenType:"Bearer", expiresIn, username}
        S->>S: store token, navigate to dashboard
    else invalid
        C-->>S: 401 ErrorResponse (same message for unknown user / bad password)
    end

    S->>W: GET /api/tasks?status=TODO&sort=dueDate,asc<br/>Authorization: Bearer <JWT>
    W->>F: forward incl. Authorization header
    F->>F: verify signature + exp, set SecurityContext
    alt token missing/invalid/expired
        F-->>S: 401 ErrorResponse
        S->>S: clear token, redirect to /login
    else token valid
        F->>C: authenticated request
        C->>SV: list(userId, status, sort)
        SV->>DB: SELECT ... WHERE user_id = ? AND status = ? ORDER BY due_date
        DB-->>SV: rows
        SV-->>C: Task DTOs (overdue computed)
        C-->>S: 200 [Task]
    end

    Note over C,DB: GET/PUT/DELETE /api/tasks/{id} query by (id, user_id).<br/>Not found OR not owned → 404 (FR-6, no existence leak).
```

## 4. Data model
```mermaid
erDiagram
    USERS ||--o{ TASKS : owns
    USERS {
        bigserial id PK
        varchar50 username UK
        varchar100 password_hash
        timestamptz created_at
    }
    TASKS {
        bigserial id PK
        bigint user_id FK "ON DELETE CASCADE"
        varchar120 title
        varchar2000 description
        varchar20 status "TODO | IN_PROGRESS | DONE"
        date due_date
        timestamptz created_at
        timestamptz updated_at
    }
```
Indexes on `tasks(user_id, status)` and `tasks(user_id, due_date)` support the list, filter and sort queries (NFR-6). Overdue is computed when the data is read (`due_date < today AND status <> 'DONE'`). It is never stored, so it cannot go stale.

## 5. Local topology (Docker Compose)
```mermaid
flowchart LR
    b(["Browser"]) -- ":5173" --> fe["frontend<br/>nginx:80"]
    fe -- "/api/ → backend:8080" --> be["backend<br/>Spring Boot :8080"]
    be -- "db:5432" --> db[("db<br/>postgres:16-alpine<br/>volume db-data")]
    b -. ":8080 (direct, dev/debug)" .-> be
```

## 6. AWS deployment topology
```mermaid
flowchart TB
    user(["👤 Browser"])
    subgraph edge["AWS edge"]
        cf["CloudFront<br/>HTTPS, security headers<br/>default → S3 · /api/* → EC2"]
    end
    subgraph region["AWS region"]
        s3[("S3 bucket (private)<br/>SPA build<br/>OAC-only access")]
        ecr[("ECR<br/>backend images<br/>tag = git SHA")]
        ssm[["SSM Parameter Store<br/>/taskmanager/env/*<br/>SecureString secrets"]]
        subgraph vpc["VPC 10.0.0.0/16"]
            subgraph pub["Public subnets (2 AZ)"]
                ec2["EC2 t3.small (AL2023, IMDSv2)<br/>Docker: backend :8080<br/>SG: 8080 from CloudFront prefix list only"]
            end
            subgraph priv["Private subnets (2 AZ)"]
                rds[("RDS PostgreSQL 16<br/>not public, encrypted<br/>SG: 5432 from EC2 SG only")]
            end
        end
    end
    gh["GitHub Actions<br/>(OIDC role, no keys)"]

    user -- HTTPS --> cf
    cf -- "OAC (SigV4)" --> s3
    cf -- "HTTP :8080 /api/*" --> ec2
    ec2 -- 5432 --> rds
    ec2 -- "read config at start" --> ssm
    ec2 -- "pull image" --> ecr
    gh -- "push image / s3 sync / invalidate / SSM send-command" --> region
```
- The browser sees **one origin** (the CloudFront domain): the SPA and `/api/*` share it, so production needs no CORS. `APP_CORS_ALLOWED_ORIGINS` is still set to the CloudFront URL as defense in depth.
- Secrets are generated by Terraform, stored in SSM SecureString, and injected as environment variables when the container starts (NFR-1, NFR-4).
- Operator access goes through SSM Session Manager. No SSH port is open.
- The code is in [`../infra/terraform/`](../infra/terraform/), and the deploy workflow is [`capstone-deploy.yml`](../../.github/workflows/capstone-deploy.yml).

## 7. Configuration
| Variable | Local (compose) | CI | AWS |
|---|---|---|---|
| `SPRING_DATASOURCE_URL`/`USERNAME`/`PASSWORD` | `.env` | Testcontainers (dynamic) | SSM (`PASSWORD` is a SecureString) |
| `APP_JWT_SECRET` | `.env` (dev value) | test profile value | SSM SecureString (generated, 384-bit) |
| `APP_JWT_EXPIRATION_MINUTES` | `.env` | default | SSM |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | n/a | `https://<cloudfront-domain>` |

## 8. Key decisions (ADRs)
| ADR | Decision |
|---|---|
| [0001](adr/0001-stateless-jwt-authentication.md) | Stateless JWT bearer authentication |
| [0002](adr/0002-flyway-for-schema-migrations.md) | Flyway for schema migrations, with Hibernate `validate` |
| [0003](adr/0003-monorepo.md) | A monorepo for the spec, backend, frontend, infra and agent config |
| [0004](adr/0004-spa-on-s3-cloudfront.md) | Host the SPA on S3 with CloudFront (OAC) and route `/api/*` through CloudFront |

## 9. Risks and trade-offs
| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| The JWT is stored in `localStorage`, so XSS could steal it | Medium | High | React escaping, no `dangerouslySetInnerHTML`, CSP and security headers, short expiry (60 min). Exercise: httpOnly-cookie refresh tokens |
| A token can't be revoked before it expires | Medium | Medium | Short TTL. Rotating the secret logs everyone out. Exercise: a denylist or refresh tokens |
| A single EC2 instance and single-AZ RDS (no HA) | Medium | High | Acceptable for a portfolio. The path forward is an ALB with an ASG or ECS, plus Multi-AZ RDS |
| The CloudFront → EC2 hop is plain HTTP | Low | Medium | The security group allows only CloudFront ranges. Add an ALB and ACM for end-to-end TLS |
| Migration drift between environments | Low | High | Flyway is the only writer of the schema, `ddl-auto=validate`, and Testcontainers runs every migration in CI |
| CORS misconfiguration blocks the app or opens it up | Medium | Medium | Same-origin `/api` proxy in every environment, origins come from the environment, and there is no `*` |
| AWS cost overrun | Medium | Medium | Small instances, no NAT, a cost warning, and a documented `terraform destroy` |
| Agents drift from the spec | High | Medium | AGENTS.md "spec is source of truth", contract-first prompts, acceptance-criteria tests, a review agent |
