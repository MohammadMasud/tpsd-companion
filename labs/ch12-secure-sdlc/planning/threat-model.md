# Threat model: Task Manager capstone (STRIDE)

> Book: Chapter 12, *Phases of Secure Software Development → Planning*, step 3: "Develop a Threat Model … identify assets, understand systems, understand threats, categorize threats, and rank the threats." High-ranked threats are mitigated. Moderate and low ones are documented so the team can respond quickly if they materialize.
>
> System under analysis: `capstone/` (spec `capstone/specs/01-product-spec.md`): React SPA, then Spring Boot REST API with JWT, then PostgreSQL 16, deployed on AWS (CloudFront with S3, EC2, RDS) through GitHub Actions and Terraform.

## 1. Identify assets
| ID | Asset | Why it matters (CIA) |
|---|---|---|
| A1 | User credentials (password hashes) | **C**: reused passwords put users' other accounts at risk |
| A2 | Task data (titles, descriptions, due dates) | **C**: personal and sometimes sensitive. **I**: users rely on it |
| A3 | JWT signing secret | **C/I**: whoever holds it can impersonate any user |
| A4 | Database credentials and AWS keys | **C/I/A**: full compromise |
| A5 | Service availability (API, DB) | **A**: spec NFR-6, task list p95 under 300 ms |
| A6 | Audit and security logs | **I**: needed for detection and forensics (Monitoring phase) |
| A7 | Source code and CI pipeline | **I**: a supply-chain attack ships malicious code to every user |

## 2. Understand the system: data-flow diagram with trust boundaries
```mermaid
flowchart LR
  subgraph Internet["Trust boundary 1: Internet (untrusted)"]
    U([User browser])
    ATT([Attacker])
  end
  subgraph Edge["Trust boundary 2: AWS edge"]
    CF[CloudFront + S3<br/>React SPA]
  end
  subgraph VPC["Trust boundary 3: AWS VPC (private subnets)"]
    API[Spring Boot API<br/>JWT auth, validation]
    DB[(PostgreSQL / RDS<br/>users, tasks)]
    LOG[(Logs / CloudWatch)]
  end
  subgraph Supply["Trust boundary 4: build and supply chain"]
    GH[GitHub repo + Actions]
    DEP[Maven / npm registries]
    AG[AI coding agent]
  end
  U -- "HTTPS GET static assets" --> CF
  U -- "HTTPS /api/** + Bearer JWT" --> API
  ATT -. "same entry points" .-> API
  API -- "JDBC/TLS, least-privilege user" --> DB
  API -- "structured security events" --> LOG
  DEP -- "dependencies" --> GH
  AG -- "generated code via PR" --> GH
  GH -- "Terraform + deploy" --> VPC
```
Every arrow that **crosses a boundary** is a place to validate, authenticate, encrypt and log.

## 3–4. Understand and categorize threats (STRIDE)
| ID | STRIDE | Threat | Element | Mitigation | Lab link |
|---|---|---|---|---|---|
| T1 | **S**poofing | Forged JWT because the signing secret leaked (hardcoded or committed) | A3, API | Secret from env or secret manager, gitleaks in CI, rotation runbook | VULN-2 |
| T2 | **S**poofing | Credential stuffing or brute force on `/api/auth/login` | API | Rate limiting, lockout or backoff, alert on failed-login bursts | monitoring R1 |
| T3 | **T**ampering | SQL injection through query parameters (`status`, `sort`) | API to DB | JPA or parameterized queries, allow-list `status` and `sort` | VULN-1 |
| T4 | **T**ampering | Invalid data (10k-char titles, unknown status) corrupts reports | API, DB | Bean Validation (FR-3), DB `CHECK` constraints | VULN-5 |
| T5 | **T**ampering | Malicious dependency or AI-generated backdoor merged | GitHub | Required reviews, Dependabot, SCA, SAST, signed commits | controlling/ |
| T6 | **R**epudiation | A user denies deleting tasks, and there is no trail | API, Logs | Audit log of who did what and when (no secrets in logs) | monitoring/ |
| T7 | **I**nformation disclosure | IDOR: user B reads user A's task by guessing an id | API | Scope every query by `user_id`, return 404 (FR-6) | VULN-4 |
| T8 | **I**nformation disclosure | Password hashes cracked after a DB leak | A1 | BCrypt (NFR-1), never MD5 or plaintext | VULN-3 |
| T9 | **I**nformation disclosure | Stack traces or SQL in error responses | API | One error shape (NFR-2), generic 500 | VULN-6 |
| T10 | **I**nformation disclosure | Traffic sniffing | Internet to Edge to API | TLS everywhere, HSTS, TLS to RDS | |
| T11 | **D**enial of service | Huge payloads or unbounded `GET /api/tasks` | API, DB | Body size limits, pagination, indexes `(user_id, status)` | Lab 13 |
| T12 | **D**enial of service | CPU or memory abuse goes unnoticed | API | Resource monitoring and alerts (book Monitoring step 5) | monitoring/ |
| T13 | **E**levation of privilege | CORS `*` lets a malicious site call the API with a stolen token | API | CORS restricted to configured origins (NFR-1) | |
| T14 | **E**levation of privilege | Over-privileged DB user, or AWS keys in CI | DB, CI | Least-privilege DB role, GitHub OIDC to AWS (no long-lived keys) | |

## 5. Rank the threats
Use **likelihood × impact** (1–3 each). Mitigate everything rated 6 or above before release, and document the rest with a response plan (book: Planning step 3).

| Threat | Likelihood | Impact | Score | Decision |
|---|---|---|---|---|
| T7 IDOR | 3 | 3 | **9** | Mitigate now and add a security test |
| T3 SQL injection | 2 | 3 | **6** | Mitigate now (JPA, allow-list) and add a SAST rule |
| T1 Leaked JWT secret | 2 | 3 | **6** | Mitigate now (env, gitleaks) |
| T2 Brute force | 3 | 2 | **6** | Mitigate now (rate limit and alert) |
| T8 Weak hashing | 1 | 3 | 3 | Already mitigated by BCrypt. Keep a test |
| T9 Error leakage | 2 | 1 | 2 | Document. Verified by test |
| T11 DoS through large lists | 2 | 2 | 4 | Document. Pagination is in the backlog |
| T5 Supply chain | 2 | 3 | **6** | Mitigate (SCA, review gate, pinned actions) |

## Security assumptions (book: Planning step 6)
Write these down, because they are the first thing to break when the system's context changes:
- The API is reached only over HTTPS through CloudFront or a load balancer. TLS terminates in AWS.
- One role ("User") only. **If admin or sharing features arrive (spec §9 lists sharing as out of scope), re-run this threat model.**
- Task descriptions are *not* meant to hold regulated data (PHI, card data). If that changes, encryption at rest and data masking requirements apply (book: *Design and Development* guidelines).
- The AI coding agent never receives production secrets or real user data in prompts.

## Exercise
Add the **refresh token** feature (an exercise listed in spec §9) to the DFD, then add at least three new STRIDE rows for it, such as token theft from `localStorage`, replay, and missing revocation. Rank them.
**Acceptance criteria:** the diagram shows where the refresh token is stored and sent, each new threat has a mitigation and a score, and at least one new abuse case is added to `abuse-cases.md`.
