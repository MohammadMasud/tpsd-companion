# Runbook: Task Manager API

> Book: Chapter 17, *Operational Excellence*: "Make sure the support process is documented, reviewed, and tested through simulation". Also: "Never for a moment assume that you won't have production issues." Chapter 18, *Documentation*: documentation is how knowledge is shared, and withholding it is not job security.
>
> Rule: every alert links to a section here. If you handled an incident without this runbook, update the runbook.

| | |
|---|---|
| **Service** | `task-api` (Spring Boot), `task-web` (React on CloudFront), PostgreSQL (RDS) |
| **Owners** | *team / channel `#task-manager`* |
| **On-call** | *PagerDuty schedule "task-manager"* |
| **Dashboards** | *link* |
| **Logs** | *CloudWatch log group `/task-manager/api`* |
| **Last reviewed / drilled** | *2026-02-20 / 2026-02-27 (game day)* |

## 1. Architecture in 30 seconds
*Browser → CloudFront (SPA) → ALB → `task-api` on EC2 (2 instances) → RDS PostgreSQL 16 (Multi-AZ). Config comes from environment variables. Secrets are in AWS Secrets Manager.*

## 2. Health checks
```bash
curl -fsS https://api.example.com/actuator/health          # expect {"status":"UP"}
curl -fsS https://api.example.com/actuator/health/db       # DB connectivity
```

## 3. Alerts and what to do
### ALERT: `api-5xx-rate-high` (5xx > 2% for 5 min)
1. Check the dashboard. Did it start right after a deploy? (Chapter 17 *Debugging*: "look for what has changed")
2. If yes, **roll back first, investigate later**: redeploy the previous image tag (see §5).
3. If not, check DB health (§3, `db-connections-high`) and the logs: `fields @timestamp, message | filter level="ERROR" | sort @timestamp desc | limit 50`
4. Escalate to the backend owner after 15 minutes without progress.

### ALERT: `db-connections-high` (> 80% of max)
1. Look for long-running queries: `SELECT pid, now()-query_start AS age, left(query,80) FROM pg_stat_activity WHERE state <> 'idle' ORDER BY age DESC;`
2. If a single query is stuck: `SELECT pg_cancel_backend(<pid>);` (cancel before you terminate)
3. Look for a missing index or a new slow query (`EXPLAIN ANALYZE`, Lab 13)

### ALERT: `auth-bruteforce` (R1 in Lab 12 monitoring)
1. Identify the source IPs from the security log. Add a WAF rate-based block.
2. Check whether any login from those IPs **succeeded**. If so, treat it as a security incident: `labs/ch12-secure-sdlc/controlling/incident-response.md`

### ALERT: `disk-usage-high` / `cpu-high`
1. Chapter 12 *Monitoring*: unusual resource use with no obvious cause may be abuse. Check the traffic patterns before simply scaling up.

## 4. Common tasks
| Task | How |
|---|---|
| Rotate the JWT secret | update it in Secrets Manager, then rolling restart. **All users are logged out**, so announce it first |
| Scale out | *ASG desired capacity +1* |
| Run a DB migration manually | *never in prod; migrations run in the pipeline* |
| Restore the DB | *RDS point-in-time restore to a NEW instance, verify, then switch* |

## 5. Deploy and rollback
```bash
gh workflow run deploy.yml -f image_tag=v1.0.3    # roll back to the previous tag
```

## 6. Escalation
| Level | Who | When |
|---|---|---|
| 1 | on-call engineer | immediately |
| 2 | backend owner | after 15 min, or for SEV-1 |
| 3 | engineering manager + security | data exposure, or more than 1 hour of outage |
