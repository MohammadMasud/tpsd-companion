# Lab 12: Secure SDLC, from threat model to incident response

> ## ⚠️ WARNING: INTENTIONALLY VULNERABLE CODE
> `execution/vulnerable/` contains **deliberately insecure code** for **local learning only**.
> **Never deploy it, never expose it to a network, never copy its patterns.** It binds to `127.0.0.1`, and the tests run it in memory.

## Book chapter and sections
**Chapter 12: Software Development and Security** (pp. 174–185): *The Goal of Software Security* (the CIA triad) and *Phases of Secure Software Development*: **Planning, Execution, Monitoring, Controlling**.

The book's central argument is that security can't be bolted on at the end by "the security guy in a cubicle". It has to be built in from inception, as a shared responsibility across the whole SDLC and as a culture more than a process. This lab walks the Task Manager capstone through all four phases.

## How the lab maps to the book
| Book phase | What the book asks for | Folder | Artifacts |
|---|---|---|---|
| **Planning** | SMART security goals, SDLC tollgates, a threat model (assets, system, threats, categories, ranking), a security test plan, documented assumptions, a Security Response Plan | [`planning/`](planning/) | [`threat-model.md`](planning/threat-model.md) (STRIDE + Mermaid DFD with trust boundaries), [`security-requirements.md`](planning/security-requirements.md) (goals, SR table, tollgates, test plan), [`abuse-cases.md`](planning/abuse-cases.md) |
| **Execution** | security requirements and abuse cases, secure design guidelines (ORM against SQLi, log every access), a static analyzer during development, security test cases as a release precondition, secure deployment | [`execution/`](execution/) | `vulnerable/app.py` vs `fixed/app.py`, plus 23 pytest exploit tests |
| **Monitoring** | rescan code, watch authorized and unauthorized access, data movement and resources, automate, quantify, visualize | [`monitoring/`](monitoring/) | logging guidance, [`detect.py`](monitoring/detect.py) alert rules and tests |
| **Controlling** | act on what monitoring finds: contain, shut down if needed, patch promptly, feed lessons back into planning | [`controlling/`](controlling/) | [`incident-response.md`](controlling/incident-response.md), [`scanning.md`](controlling/scanning.md) (pip-audit, npm audit, Dependency-Check, semgrep, gitleaks), [`semgrep-rules.yml`](controlling/semgrep-rules.yml) |

### The six planted flaws, with their CIA impact
| # | Flaw | Exploit in the tests | CIA hit | Fix | Spec / SR |
|---|---|---|---|---|---|
| VULN-1 | SQL injection in `?status=` | tautology returns everyone's tasks, and a `UNION` dumps password hashes | **C, I** | allow-list plus parameterized query | SR-3 |
| VULN-2 | Hardcoded signing secret | forge a token for user 1 with the key from the repo | **C, I** | secret from env (≥ 32 chars), refuse to start otherwise | NFR-1, SR-1 |
| VULN-3 | Unsalted MD5 passwords | identical hashes for identical passwords, cracked by a 5-word table | **C** | salted scrypt or PBKDF2 (BCrypt in the capstone) | NFR-1, SR-4 |
| VULN-4 | IDOR | Bob reads **and deletes** Alice's task by id | **C, I** | scope every query by `user_id`, return 404 | FR-6, SR-2 |
| VULN-5 | No input validation | empty, 10k-char or missing titles, `status=HACKED`, `dueDate="next tuesday"` | **I, A** | allow-list validation (FR-3) plus DB `CHECK`s | FR-3, SR-5 |
| VULN-6 | Verbose errors | 500 with exception text, SQL and stack trace | **C** | one generic error shape, details in server logs only | NFR-2, SR-6 |

## Learning goals
- Produce the book's **Planning** artifacts for a real system: SMART goals, tollgates, a STRIDE threat model with trust boundaries, ranked threats, and abuse cases
- Recognize, exploit (safely, locally) and fix six of the most common web flaws, and explain each in CIA terms
- Write **security test cases** that prove a fix and guard against regressions
- Emit useful **security logs** and turn them into **alerts**
- Run **SCA, SAST and secret scanning**, and understand what each one *can't* find
- Lead the first 30 minutes of a **security incident**

## Prerequisites
- Python 3.10 or later, **or** Docker (the commands below use `python:3.11-slim`)
- Docker for the scanners in `controlling/` (semgrep, gitleaks, Dependency-Check, pip-audit)
- Optional: `curl` to poke the apps by hand

## How to run
```bash
cd labs/ch12-secure-sdlc

# Option A: local Python 3.10+
python -m venv .venv && source .venv/bin/activate
pip install -r execution/requirements.txt
(cd execution && pytest -v)          # 23 tests: each exploit works on vulnerable, blocked on fixed
(cd monitoring && pytest -v)         # 5 alert-rule tests

# Option B: Docker only
docker run --rm -v "$PWD":/lab -w /lab python:3.11-slim sh -c \
  "pip install -q -r execution/requirements.txt && cd execution && pytest -v && cd ../monitoring && pytest -v"
```
To try the apps by hand (localhost only):
```bash
python execution/vulnerable/app.py                       # http://127.0.0.1:5001
export TASK_API_SECRET=$(python -c 'import secrets; print(secrets.token_hex(32))')
python execution/fixed/app.py 2> security.log            # http://127.0.0.1:5002

T=$(curl -s -XPOST localhost:5001/api/auth/register -H 'content-type: application/json' \
     -d '{"username":"eve","password":"password123"}' | python -c 'import sys,json;print(json.load(sys.stdin)["token"])')
curl -s "localhost:5001/api/tasks?status=x%27%20OR%20%271%27=%271" -H "Authorization: Bearer $T"
```

## Exercises

### 1. Read the threat model, then extend it (Planning)
Read `planning/threat-model.md`. Add the refresh-token feature, as described in the exercise at the bottom of that file.
**Acceptance criteria:** the DFD shows the new data flow, at least three new STRIDE rows are ranked, and threats scoring 6 or more have a mitigation and a matching SR in `security-requirements.md`.

### 2. Exploit before you fix (Execution)
Before reading `fixed/app.py`, take `vulnerable/app.py` and, for each `# VULN-n`, write one sentence on **how** you would exploit it and **which CIA property** it breaks. Then read `tests/test_exploits.py` and compare.
**Acceptance criteria:** six sentences, each naming the CIA property. You can run one exploit by hand with `curl`.

### 3. Fix it yourself
Copy `vulnerable/app.py` to `execution/mine/app.py` and fix it **without looking at `fixed/`**. Run the tests against your version with `TPSD_FIXED_VARIANT=mine pytest -k blocked` (the fixtures load `mine/app.py` in place of `fixed/app.py`). Your `create_app` must accept `secret_key=`, as the fixed one does. Then run `diff -u fixed/app.py mine/app.py`.
**Acceptance criteria:** all "blocked" tests pass against `mine`, and you can justify every difference from `fixed/`.

### 4. Add a seventh flaw and its test
Add **missing rate limiting on login** (SR-8, abuse case AC-6) to the vulnerable app's story. Write `test_brute_force_works_on_vulnerable` (100 wrong passwords, all answered with 401 and never slowed) and `test_brute_force_blocked_on_fixed` (after N failures, the response is 429). Then implement the limit in `fixed/`.
**Acceptance criteria:** both tests pass, and the limit applies per username **and** per IP, so an attacker can't bypass it by rotating one of them.

### 5. Scan and compare (Controlling)
Run every command in `controlling/scanning.md` against `execution/` and the capstone. Fill in a table of what each tool found and what it **missed**, compared with the six VULNs.
**Acceptance criteria:** a table with tools as columns and VULN-1…6 as rows. Write one paragraph on why the book says a zero-finding SAST report "does not guarantee secured software".

### 6. Write a semgrep rule
The capstone uses Spring Data JPA. Write a semgrep rule that flags `@Query` annotations or `EntityManager.createQuery` calls built with string concatenation, and add it to `controlling/semgrep-rules.yml`.
**Acceptance criteria:** the rule fires on a small bad example and stays quiet on a parameterized one. Include both examples in a comment.

### 7. Monitoring and the incident drill
Do the three exercises in `monitoring/README.md`. Then run the tabletop exercise at the bottom of `controlling/incident-response.md` with at least one other person.
**Acceptance criteria:** R1 fires from your own traffic, R4 exists with a test, and the drill's four outputs are written down.

## Use your agent
1. *"Act as a security reviewer. Review `execution/vulnerable/app.py` against the OWASP Top 10. For each finding give the line, the CWE, the CIA impact, an exploit sketch, and a fix. Do not modify files."*
2. *"Write a pytest test that proves the IDOR in `vulnerable/app.py` (Bob can delete Alice's task) and fails against `fixed/app.py` for the right reason (404, and the task still exists)."*
3. *"Here is our threat model (paste `planning/threat-model.md`). Which threats are missing for a JWT-based SPA hosted on CloudFront? Rank them by likelihood × impact."*
4. *"Implement per-IP and per-username login rate limiting in `fixed/app.py` without adding new dependencies. Emit an `auth.rate_limited` security event. Show the diff first."*
5. *"Generate a GitHub Actions workflow that runs semgrep, gitleaks and npm audit on every PR and nightly, pinning actions by commit SHA."*

## Review the agent's output
- [ ] Does its "fix" use **parameterized queries**, or does it just escape quotes by hand? (Hand escaping is not a fix.)
- [ ] Did it move the secret to the environment **and** tell you to rotate the old one, which is already in Git history?
- [ ] For passwords, did it choose a **slow, salted** algorithm (BCrypt, scrypt, Argon2)? SHA-256 is fast and not a password hash.
- [ ] Does the IDOR fix return **404, not 403** (spec FR-6), and does it also cover update and delete, not just read?
- [ ] Does validation use **allow-lists** (enums, lengths, formats) rather than block-lists of "bad characters"?
- [ ] Did it log a **password, token or secret** anywhere? Did it leak details in error messages?
- [ ] Did it add dependencies? Check them with pip-audit or npm audit, and confirm the package really exists (agents sometimes hallucinate package names, which attackers then register).
- [ ] Did it weaken or delete a test to make the suite pass?
- [ ] Never paste real secrets, production logs or customer data into a prompt.

## Reflection questions
1. The book calls security "more of a culture than a process". Which artifact in this lab would change your team's culture most, and why?
2. Which of the six flaws would an AI coding agent be most likely to introduce, and which tollgate would catch it?
3. The book's monitoring section uses AES-128 to argue that "secure at release" decays over time. What is the equivalent for MD5 passwords, or for a dependency that was CVE-free at release?
4. When is shutting a service down (the book's extreme control measure) the right call, and who should have the authority to make it?
5. The threat model lists security assumptions. Which assumption in the capstone is most likely to become false in two years?
