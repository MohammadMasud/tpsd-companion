# Security incident response checklist (Security Response Plan)

> Book: Chapter 12, *Planning* step 7 (create a **Security Response Plan, SRP** during planning, with procedures, roles and responsibilities) and *Controlling* (use monitoring results to act: mitigate the threat or minimize damage, as an extreme measure shut the service down temporarily, apply fixes and patches promptly, and **feed lessons back into planning**).

Print this, or keep it next to the on-call runbook. Fill in the names **before** you need them.

## Roles
| Role | Who | Responsibility |
|---|---|---|
| Incident Commander (IC) | _on-call lead_ | owns the timeline, makes decisions, keeps everyone focused |
| Tech lead | _backend owner_ | investigation and fix |
| Comms lead | _product or manager_ | status page, customer and stakeholder updates |
| Security or privacy contact | _security champion / DPO_ | legal and breach-notification obligations |
| Scribe | _anyone_ | timestamps everything in the incident channel |

## Severity
| Sev | Example | Response |
|---|---|---|
| SEV-1 | Confirmed data exposure (IDOR exploited, DB dump), leaked signing secret in a public repo | all hands now. Consider the kill switch (goal G4) |
| SEV-2 | Active brute force or probing, with no confirmed breach | within 30 minutes (goal G3) |
| SEV-3 | A vulnerable dependency with no known exploitation | next business day, fix within the SLA |

## Checklist
### 1. Detect and declare (minutes 0–15)
- [ ] The alert or report is acknowledged. Open an incident channel, `#inc-YYYYMMDD-short-name`
- [ ] The IC is named, and the severity set (it can change later)
- [ ] The scribe starts a timeline (UTC)

### 2. Contain (stop the bleeding)
- [ ] **Leaked secret:** rotate the JWT secret or DB password **now**. All tokens become invalid, and that's acceptable
- [ ] **Active attacker:** block the IP or range at the WAF or security group. Disable the affected accounts or tokens
- [ ] **Exploited vulnerability:** turn on the feature flag or kill switch, or take the endpoint offline (the book's "temporarily shut down to minimize the damage")
- [ ] Preserve evidence **before** cleaning up: snapshot logs, the DB and instance disks. Don't reboot away the evidence

### 3. Investigate
- [ ] Scope: which users, which data, which time window? (`access.*` and `auth.*` events, DB audit logs)
- [ ] Entry point: which commit or deploy introduced it? (`git log`, `git bisect`, deploy history)
- [ ] Is the attacker still present? Look for persistence (new users, new keys, changed IAM)

### 4. Eradicate and recover
- [ ] Fix the root cause with a test that reproduces the exploit (as in `../execution/tests/`)
- [ ] Use the hotfix path: branch from the release tag, cherry-pick, tag (Lab 4, Exercises 5 and 6)
- [ ] Deploy, verify, then lift the containment measures one at a time while watching the monitoring

### 5. Communicate
- [ ] Give internal stakeholders a regular cadence of updates (for example every 30 minutes for SEV-1)
- [ ] Do customer and regulator notification if personal data was exposed. **Check your legal deadlines** (GDPR has 72 hours to notify the authority, and many US states have their own rules)

### 6. Learn (feedback to Planning)
- [ ] Hold a blameless postmortem within 5 business days (`../../ch17-18-craft-ethics/templates/postmortem.md`)
- [ ] Update `../planning/threat-model.md` (new threat or new ranking), the security requirements and the abuse cases
- [ ] Add or tune the monitoring rule that would have caught this sooner
- [ ] Track the action items to closure

## Tabletop exercise
Run this drill with two or three classmates or teammates (30 minutes):
> 09:12 UTC. A GitHub secret-scanning alert fires: the commit `chore: debug config` pushed `TASK_API_SECRET=...` to a **public** fork 40 minutes ago. Logs show 300 `GET /api/tasks/{id}` successes from one IP in the last 10 minutes, all with valid tokens for different users.

**Acceptance criteria:** within 30 minutes your group has (1) named the IC and the severity, (2) listed containment steps in order, with rotating the secret first, (3) written the query you would run to scope the affected users, and (4) drafted the first internal status update.
