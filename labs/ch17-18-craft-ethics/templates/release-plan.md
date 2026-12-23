# Release plan: `<product> <version>`

> Book: Chapter 17. *Release Management*: release incrementally. *Build and Deployment*: automate the build first, and the whole deployment if you can. *Software Quality Assurance*: test iteratively. The regression phase is for confidence, not for finding new bugs, and QA must be empowered to decide on the release.

| | |
|---|---|
| **Version** | *v1.1.0* (SemVer; generated from Conventional Commits, see `labs/ch04-git-workflow/`) |
| **Target date** | *2026-03-12* |
| **Release manager** | *name* |
| **Go/no-go authority** | *QA lead + product owner* (Chapter 17: SQA should be empowered to decide) |

## 1. What ships (increment)
| Req ID | Story | Status | Feature flag |
|---|---|---|---|
| *FR-4* | *Sort tasks by due date* | *Done* | — |
| *FR-7* | *Overdue highlight* | *Done* | `overdue-badge` (on for 10% of users first) |

## 2. Quality gates (all must be green)
- [ ] CI green on the release commit (unit, integration, frontend)
- [ ] Coverage ≥ 70% (NFR-3)
- [ ] Security: no HIGH SAST or SCA findings, no secrets (Lab 12, tollgate "Development")
- [ ] Regression suite passed, **with evidence linked** (Chapter 17: avoid the "it worked before" syndrome)
- [ ] Performance: task list p95 < 300 ms (NFR-6)
- [ ] Release notes drafted (`release-notes.md`)
- [ ] Runbook updated for new alerts and features (`runbook.md`)

## 3. Timeline
| When | What | Who |
|---|---|---|
| *T-5d* | *code freeze on `release/1.1` (or tag on trunk)* | |
| *T-3d* | *regression + exploratory testing* | *QA* |
| *T-1d* | *go/no-go meeting* | *all* |
| *T* | *deploy to production (automated pipeline), canary at 10%* | |
| *T+1h* | *watch dashboards, then 100%* | |
| *T+1d* | *release retrospective* | |

## 4. Deployment and rollback
- **Deploy:** *GitHub Actions `deploy.yml`, image `ghcr.io/…:v1.1.0`, Flyway migrations run first*
- **Migrations are backward compatible?** *Yes. Expand first, contract in a later release*
- **Rollback trigger:** *error rate > 2% or p95 > 600 ms for 10 minutes*
- **Rollback steps:** *redeploy the previous image tag, turn off the feature flag. DB migrations are never rolled back by hand*

## 5. Communication
| Audience | Channel | When |
|---|---|---|
| *Users* | *in-app banner + release notes* | *T* |
| *Support* | *briefing + FAQ* (Chapter 17: support calls will come, even for great software) | *T-2d* |

## 6. Go/no-go record
| Date | Decision | Open risks accepted | Signed off by |
|---|---|---|---|
