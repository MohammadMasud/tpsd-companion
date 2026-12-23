# Monitoring: security logging and alerting

> Book: Chapter 12, *Monitoring*. Security doesn't stop at release, because no amount of testing proves a system free of vulnerabilities. The book lists nine areas to monitor. The table maps each one to the capstone.

| # | Book's monitoring area | Capstone implementation | Here |
|---|---|---|---|
| 1 | Periodically re-scan the code base for new vulnerabilities | semgrep, Dependency-Check and gitleaks on every PR **and** nightly on `main` | `../controlling/scanning.md` |
| 2 | Watch authorized users' access to assets | `access.denied_or_missing` events, audit trail of task deletes | `detect.py` R2 |
| 3 | Watch unauthorized access and attempts | `auth.login_failed`, `auth.invalid_token` | `detect.py` R1, R3 |
| 4 | Watch inbound and outbound data movement | alert on unusual response volume per user (for example more than 5,000 tasks read per hour) | exercise |
| 5 | Watch server resources (CPU, memory, disk, network) | CloudWatch alarms or Prometheus with Grafana. Spring Boot Actuator metrics (NFR-4) | exercise |
| 6 | Periodic pen, stress and load tests | OWASP ZAP baseline weekly, k6 load test before release | |
| 7 | Prefer automated monitoring to manual | rules as code (`detect.py` here, log-platform alerts in real life) | `detect.py` |
| 8 | Quantify security | a weekly scorecard: open HIGH findings, mean time to remediate, alert counts | exercise |
| 9 | Prefer visual presentation | a dashboard (Grafana or CloudWatch) with the scorecard and alert trends | |

## What to log (and what never to log)
Log **security events** as one JSON object per line, on their own logger, so they can be parsed, shipped and alerted on. `../execution/fixed/app.py` does exactly this.

| Field | Example | Why |
|---|---|---|
| `ts` | `2026-03-01T09:01:52+00:00` (UTC, ISO 8601) | ordering and correlation |
| `event` | `auth.login_failed` | a stable name that alert rules match on |
| `ip` | `203.0.113.66` | per-source rules (behind a proxy, use the trusted `X-Forwarded-For` hop) |
| `user_id` | `2` | who (an id, not a name, when possible) |
| `path`, `task_id` | `/api/tasks/105` | what was targeted |
| `request_id` | `b7e1…` | joins app, proxy and DB logs |

**Never log:** passwords (even wrong ones), tokens or session ids, secrets, full credit card or government ids, or full request bodies by default. Treat task descriptions as personal data. `test_fixed_app_logs_security_events` checks that the wrong password isn't logged.

Event catalog used in this lab: `auth.login_succeeded`, `auth.login_failed`, `auth.invalid_token`, `access.denied_or_missing`, `input.rejected`.

## Alert rules (try them)
```bash
cd labs/ch12-secure-sdlc/monitoring
python detect.py sample-security.log           # prints 3 alerts, exits 1 because there are HIGH alerts
python detect.py sample-security.log --failed-logins 10
pytest -q                                       # rule tests
```
| Rule | Condition (per IP, 60 s sliding window) | Severity | First response |
|---|---|---|---|
| R1 brute force | ≥ 5 `auth.login_failed` | HIGH | block or rate-limit the IP at the WAF, check whether any login from that IP succeeded |
| R2 IDOR probing | ≥ 10 `access.denied_or_missing` | HIGH | suspend the token or user, check whether any 200s were served for foreign ids |
| R3 token tamper | any `auth.invalid_token` | LOW | review in daily triage. A burst means someone is attacking the signing key |

Make each alert **actionable**. It should link to a runbook step (see `../../ch17-18-craft-ethics/templates/runbook.md`). An alert that nobody knows how to handle is noise, and noise trains people to ignore alerts.

## Production equivalents
- **AWS:** CloudWatch Logs metric filters with alarms, then SNS to PagerDuty or Slack. GuardDuty and WAF rate-based rules.
- **Self-hosted:** Loki or Elasticsearch with Grafana or Kibana alerting. Prometheus Alertmanager for resource metrics.
- **Spring Boot (capstone):** log with Logback and a JSON encoder (`logstash-logback-encoder`). Publish `AuthenticationFailureBadCredentialsEvent` listeners as security events.

## Exercises
1. **Run the fixed app and watch the events.** Run `TASK_API_SECRET=$(python -c 'import secrets;print(secrets.token_hex(32))') python ../execution/fixed/app.py 2> security.log`, make five bad logins with `curl`, then run `python detect.py security.log`. *Accepted when:* R1 fires from your own traffic.
2. **Add rule R4 for data exfiltration** (book area 4): more than 200 `GET /api/tasks/{id}` successes by one user in 5 minutes. The fixed app must emit a new `data.read` event for this. *Accepted when:* there is a new test in `test_detect.py` and the event is in the catalog above.
3. **Security scorecard** (book areas 8 and 9): write a script or spreadsheet that turns a week of alerts and scan results into four numbers and a chart. *Accepted when:* it shows a trend line, and you can say what "good" looks like for each number.
