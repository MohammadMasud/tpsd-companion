# Abuse cases: Task Manager

> Book: Chapter 12, *Execution → Requirement Analysis*: document the functional and non-functional security requirements, "sometimes dubbed as abuse cases", so the software can be verified to have them built in.

An **abuse case** is a user story told from the attacker's side. Each one should end up as a security requirement (SR) and at least one automated test.

| ID | As a… | I want to… | So that… | Counter-measure | SR | Test |
|---|---|---|---|---|---|---|
| AC-1 | logged-in user | change the id in `GET /api/tasks/{id}` | I can read other people's tasks | Owner-scoped queries, 404 | SR-2 | `test_idor_*` |
| AC-2 | logged-in user | send `DELETE /api/tasks/{id}` for ids that aren't mine | I can destroy other users' data | Owner-scoped delete | SR-2 | `test_idor_*` |
| AC-3 | attacker | put `x' OR '1'='1` or a `UNION SELECT` in `?status=` | I can dump tasks and password hashes | Parameterized queries, enum allow-list | SR-3 | `test_sql_injection_*` |
| AC-4 | attacker who read the public repo | sign my own token with the leaked key | I can log in as anyone | Secret from env, gitleaks, rotation | SR-1 | `test_hardcoded_secret_*` |
| AC-5 | attacker with a DB dump | crack password hashes offline | I can reuse passwords on other sites | Salted, slow hashing | SR-4 | `test_weak_password_hash_*` |
| AC-6 | attacker | try 10,000 passwords against `alice` | I can take over her account | Rate limit, alert R1 | SR-8, SR-7 | `monitoring/test_detect.py` |
| AC-7 | attacker | send malformed input and read the error | I can learn table names and file paths | Generic NFR-2 errors | SR-6 | `test_error_leak_*` |
| AC-8 | attacker | create tasks with 10 MB titles in a loop | I can fill the disk or slow everyone down | Length limits, body-size limit, rate limit | SR-5, SR-8 | `test_missing_validation_*` |
| AC-9 | malicious contributor, or a careless agent | slip a dependency with a known CVE or a backdoor into a PR | I can compromise production | Review gate, SCA, SAST, pinned versions | SR-10 | CI |
| AC-10 | insider | read task descriptions straight from the DB console | I can snoop on users | Least privilege, audit DB access, masking if data is sensitive | | manual |

## Exercise
Write three more abuse cases: one for **sorting** (`?sort=`), one for the **dashboard summary**, and one where the attacker is **an AI agent with repo access**, for example a prompt injection hidden in an issue.
**Acceptance criteria:** each has a counter-measure, maps to an SR (new or existing), and names a test you could automate.
