# On-call handoff: `<from>` → `<to>`, week of `<date>`

> Book: Chapter 17, *Team Building* ("ensure the owner is assigned and known", and avoid the "it's not my responsibility" syndrome) and *Operational Excellence* (post-production support needs deliberate focus).
> Do the handoff **live** (15 minutes, call or in person), then post this document in the team channel.

## 1. Status at handoff
| | |
|---|---|
| Overall health | 🟢 / 🟡 / 🔴 *short reason* |
| Open incidents | *INC-123 (SEV-3): slow dashboard for 3 users, waiting on index migration* |
| Ongoing changes / deploys | *v1.1.0 canary at 10%, go to 100% Tuesday if error rate < 1%* |
| Silenced or muted alerts | *`disk-usage-high` on worker-2 until Wed (log rotation fix pending)*. **Every mute has an expiry** |

## 2. What happened this week
| When | What | Action taken | Follow-up owner |
|---|---|---|---|
| *Mon 03:10* | *api-5xx spike after deploy* | *rolled back to v1.0.3* | *Bob: root cause in postmortem PM-7* |

## 3. Things to watch
- *Batch import from the partner runs Thursday 02:00 and usually raises DB CPU to 85%. That is expected*
- *Certificate for `api.example.com` expires in 20 days (ticket OPS-55)*

## 4. Runbook gaps found
- *No runbook entry for "users report being logged out". Added a draft section, please review*

## 5. Handoff checklist
- [ ] The incoming person has access: pager, dashboards, AWS console, DB read replica
- [ ] The incoming person was paged with a test alert and acknowledged it
- [ ] Open incidents walked through, with next steps clear
- [ ] Escalation contacts are current
- [ ] The outgoing person is reachable for questions for the next 24 hours: *yes / no*

**Outgoing:** *name* **Incoming:** *name* **Handoff time:** *Mon 10:00 UTC*
