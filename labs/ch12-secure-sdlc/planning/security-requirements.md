# Security goals, requirements and tollgates: Task Manager

> Book: Chapter 12, *Planning*: step 1 (SMART security goals), step 2 (SDLC tollgates with pass criteria), step 5 (security test plan), step 7 (Security Response Plan). Also *Execution → Requirement Analysis*, which says to document functional and non-functional security requirements, including abuse cases.

## 1. SMART security goals
Specific, Measurable, Achievable, Realistic, Time-bound. Adapted from the book's examples to the capstone:

| ID | Goal | Measure | By |
|---|---|---|---|
| G1 | No HIGH or CRITICAL findings from SAST (semgrep) or dependency scanning on `main` | CI gate fails otherwise | every merge |
| G2 | 100% of authentication and authorization events are logged as structured JSON | log review and the `test_fixed_app_logs_security_events` test | v1.0 |
| G3 | The on-call engineer is notified within **30 minutes** of a brute-force or IDOR-probing pattern | alert latency measured in a game day | v1.0 + 1 sprint |
| G4 | The ability to disable login and task endpoints (a kill switch) within 15 minutes if user data is being exfiltrated | runbook drill | v1.0 |
| G5 | Every security requirement below has at least one automated security test | traceability table | each release |

## 2. Security requirements (traceable IDs, priority 1 = highest)
| ID | Pri | Requirement | Spec link | CIA | Verified by |
|---|---|---|---|---|---|
| SR-1 | 1 | Every `/api/tasks/**` request requires a valid, unexpired JWT signed with a secret that is **not** in source control | NFR-1 | C, I | VULN-2 tests, gitleaks |
| SR-2 | 1 | A user can access only their own tasks. Other users' ids return 404 | FR-6 | C, I | VULN-4 tests |
| SR-3 | 1 | All DB access uses parameterized queries or JPA. User input is never concatenated into SQL | | I | VULN-1 tests, semgrep |
| SR-4 | 1 | Passwords are stored with BCrypt (or scrypt or Argon2), never reversible or fast hashes | NFR-1 | C | VULN-3 tests |
| SR-5 | 2 | All input is validated against allow-lists (title 1–120, description ≤ 2000, status enum, ISO date) | FR-3 | I, A | VULN-5 tests |
| SR-6 | 2 | Errors use the NFR-2 shape and never reveal stack traces, SQL or file paths | NFR-2 | C | VULN-6 tests |
| SR-7 | 2 | Failed logins, invalid tokens and denied access are logged with timestamp, IP, user id and path, and **never** passwords or tokens | NFR-4 | I | log test |
| SR-8 | 2 | Login is rate-limited (for example 10 per minute per IP and per username) | | A | *exercise* |
| SR-9 | 3 | CORS allows only configured origins. Security headers are set (HSTS, X-Content-Type-Options, CSP on the SPA) | NFR-1 | C | ZAP baseline scan |
| SR-10 | 3 | Dependencies with known HIGH CVEs block the build | | C, I, A | Dependency-Check, npm audit |

## 3. Tollgates (pass criteria per SDLC stage)
| Stage | Tollgate | Pass criteria (from the book, adapted) |
|---|---|---|
| Requirements | Security requirements review | SR table signed off by the security champion (the book's Information Security Officer). Abuse cases reviewed |
| Design | Threat model review | `threat-model.md` updated. All threats scoring 6 or more have a mitigation owner |
| Development | Code scan | 100% of critical and 80% or more of moderate SAST findings resolved (the book's example). No secrets found by gitleaks |
| Testing | Security test execution | 100% of security test cases executed and passed, **with evidence** (CI logs) |
| Deployment | Environment review | TLS on, DB in a private subnet, least-privilege IAM, OS and container image patched |
| Operations | Response readiness | Security Response Plan (`../controlling/incident-response.md`) reviewed and drilled |

## 4. Security test plan (summary)
- **Unit and integration:** one test per SR (see `../execution/tests/`). In the capstone, use MockMvc and Testcontainers.
- **SAST:** semgrep on every PR. **SCA:** Dependency-Check, npm audit or pip-audit on every PR and nightly.
- **Secrets:** gitleaks pre-commit hook and CI job.
- **DAST:** OWASP ZAP baseline against the staging environment, weekly (book: Monitoring step 6, periodic pen testing).
- **Manual:** a quarterly abuse-case walkthrough (`abuse-cases.md`).

## Exercise
Rewrite G3 for your own team so it is truly SMART, and add **SR-11** for the refresh-token feature.
**Acceptance criteria:** each part of SMART is identifiable, and SR-11 has a priority, a CIA mapping and a named verification method.
