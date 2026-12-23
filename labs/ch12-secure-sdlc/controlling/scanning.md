# Scanning the capstone: dependencies (SCA), code (SAST) and secrets

> Book: Chapter 12, *Execution → Design and Development* (developers run a static security analyzer during unit testing, and functionality is released only when all critical vulnerabilities are resolved), *Monitoring* step 1 (rescan the code base periodically, because new code adds new vulnerabilities) and *Controlling* (apply bug fixes and security patches promptly). The book names commercial tools (AppScan, Veracode). The open-source tools here do the same jobs.

All commands run from the **repo root** and use Docker, so you don't need to install anything. Every tool below was run against this lab while it was being written (see "What you should see").

| Kind | Finds | Tool | CIA |
|---|---|---|---|
| SCA (dependency scanning) | known CVEs in libraries you depend on | `pip-audit`, `npm audit`, OWASP Dependency-Check | C, I, A |
| SAST (static analysis) | dangerous code patterns in **your** code | semgrep | C, I |
| Secret scanning | keys, passwords and tokens in files **and Git history** | gitleaks | C |
| DAST (dynamic) | issues in the running app | OWASP ZAP baseline | C, I, A |

## 1. Dependency scanning (SCA)
**Python (this lab):**
```bash
docker run --rm -v "$PWD":/src -w /src python:3.11-slim sh -c \
  "pip install -q pip-audit && pip-audit -r labs/ch12-secure-sdlc/execution/requirements.txt"
# See what findings look like, using a deliberately ancient dependency list:
docker run --rm -v "$PWD":/src -w /src python:3.11-slim sh -c \
  "pip install -q pip-audit && pip-audit --no-deps --disable-pip -r labs/ch12-secure-sdlc/controlling/vulnerable-deps.example"
```
**Capstone frontend (npm):**
```bash
docker run --rm -v "$PWD/capstone/frontend":/app -w /app node:20 sh -c \
  "npm ci --ignore-scripts && npm audit --audit-level=high"
```
`--audit-level=high` makes the command exit non-zero only for HIGH or CRITICAL findings. That is a sensible CI gate (goal G1 in `../planning/security-requirements.md`). Fix with `npm audit fix` and review the diff, since it can bump major versions.

**Capstone backend (Maven), with OWASP Dependency-Check:**
```bash
# Option A: the Docker image (the first run downloads the NVD database and is slow; an NVD API key helps)
docker run --rm -v "$PWD/capstone/backend":/src -v dc-data:/usr/share/dependency-check/data \
  -e NVD_API_KEY="$NVD_API_KEY" owasp/dependency-check:latest \
  --scan /src --format HTML --format JSON --out /src/target/dependency-check --failOnCVSS 7
# Option B: the Maven plugin (add it to pom.xml, then)
cd capstone/backend && ./mvnw org.owasp:dependency-check-maven:check -DfailBuildOnCVSS=7
```
Get a free NVD API key at <https://nvd.nist.gov/developers/request-an-api-key>. Without one, the first database download can take a very long time. On GitHub, **Dependabot** alerts and security updates give you most of this for free. Turn them on.

## 2. SAST with semgrep
```bash
# Community rules
docker run --rm -v "$PWD":/src -w /src semgrep/semgrep semgrep scan --metrics=off \
  --config p/python --config p/flask labs/ch12-secure-sdlc/execution/
# This lab's custom rules
docker run --rm -v "$PWD":/src -w /src semgrep/semgrep semgrep scan --metrics=off \
  --config labs/ch12-secure-sdlc/controlling/semgrep-rules.yml labs/ch12-secure-sdlc/execution/
# The capstone (Java + TypeScript)
docker run --rm -v "$PWD":/src -w /src semgrep/semgrep semgrep scan --metrics=off \
  --config p/java --config p/spring --config p/typescript --config p/react --error capstone/
```
`--error` makes semgrep exit with code 1 when it finds something, so a CI job fails.

## 3. Secret scanning with gitleaks
```bash
# Files on disk
docker run --rm -v "$PWD":/src zricethezav/gitleaks:latest dir /src --no-banner --redact -v
# Full Git history (once the repo is a Git repo). Secrets in old commits count too!
docker run --rm -v "$PWD":/src zricethezav/gitleaks:latest git /src --no-banner --redact -v
```
Add it as a **pre-commit hook** so secrets never reach a commit:
```yaml
# .pre-commit-config.yaml
repos:
  - repo: https://github.com/gitleaks/gitleaks
    rev: v8.21.2          # pin a release
    hooks: [{ id: gitleaks }]
```
If a real secret is ever committed: **rotate it first** (it's compromised from the moment of the push), then clean the history (`git filter-repo`), then follow `incident-response.md`.

> This repo contains one fake secret on purpose: `execution/vulnerable/app.py` and its copy in the exploit test. If you add repo-wide gitleaks to CI, allowlist those two paths in `.gitleaks.toml` and write down why. Don't allowlist anything else casually.

## What you should see
These results were captured while writing the lab (December 2026). Tool versions and rule sets change, so treat them as indicative.

| Tool | `execution/vulnerable/` | `execution/fixed/` |
|---|---|---|
| gitleaks | ✅ finds `SECRET_KEY` (and the copy in the exploit test) | nothing |
| semgrep `p/python` + `p/flask` | MD5 for passwords (x2) and `debug=True` | nothing |
| semgrep custom rules | SQL injection, hardcoded secret, id-only lookups (IDOR) x2 | nothing |
| pip-audit `requirements.txt` | no known vulnerabilities | no known vulnerabilities |
| pip-audit `vulnerable-deps.example` | many PYSEC advisories (requests, PyYAML, Jinja2) | n/a |

**The lesson:** the community rule sets did **not** find the SQL injection, the IDOR or the hardcoded secret in this code. The book says it directly: a zero-vulnerability report from a static analyzer does not guarantee secure software, but it is a good starting point. Combine tools, write custom rules for your own patterns, and keep the security tests in `../execution/tests/`.

## Wire it into CI (sketch)
```yaml
# .github/workflows/security.yml (example for the capstone; not active in this repo)
on:
  pull_request:
  schedule:
    - cron: "0 3 * * *"   # nightly re-scan (Monitoring step 1)
jobs:
  semgrep:
    runs-on: ubuntu-latest
    container: semgrep/semgrep
    steps:
      - uses: actions/checkout@v4
      - run: semgrep scan --config p/java --config p/typescript --error --metrics=off capstone/
  gitleaks:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
        with: { fetch-depth: 0 }
      - uses: gitleaks/gitleaks-action@v2
        env: { GITHUB_TOKEN: "${{ secrets.GITHUB_TOKEN }}" }
  npm-audit:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: cd capstone/frontend && npm ci --ignore-scripts && npm audit --audit-level=high
```
