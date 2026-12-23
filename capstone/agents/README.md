# Agent role cards (tool-neutral)

> Book: Ch 1, "Agents and Skills". *An **agent** is a role-oriented worker, defined by responsibility. A **skill** is a repeatable capability that an agent uses.*

These cards are plain markdown, so they work in **Codex, GitHub Copilot, Cursor, Gemini CLI or any chat UI**. The same roles exist as Claude Code subagents in [`../.claude/agents/`](../.claude/agents/). Both versions are generated from one source, so their content is identical.

| Card | Role | Suggested tool permissions |
|---|---|---|
| [`spec-analyst`](spec-analyst.md) | Spec Analyst (Product / Requirements Agent) | Read, Grep, Glob, Edit, Write |
| [`architect`](architect.md) | Architect Agent | Read, Grep, Glob, Write, Edit |
| [`backend-dev`](backend-dev.md) | Backend Developer Agent | Read, Grep, Glob, Edit, Write, Bash |
| [`frontend-dev`](frontend-dev.md) | Frontend Developer Agent | Read, Grep, Glob, Edit, Write, Bash |
| [`qa-engineer`](qa-engineer.md) | QA Engineer Agent | Read, Grep, Glob, Edit, Write, Bash |
| [`devops-engineer`](devops-engineer.md) | DevOps Engineer Agent | Read, Grep, Glob, Edit, Write, Bash |
| [`security-reviewer`](security-reviewer.md) | Security Reviewer Agent | Read, Grep, Glob, Bash |
| [`code-reviewer`](code-reviewer.md) | Code Review Agent | Read, Grep, Glob, Bash |

## The team, and the order you use them in
```
spec-analyst → architect → backend-dev ┐
                         → frontend-dev ┴→ qa-engineer → devops-engineer → security-reviewer → code-reviewer
                                    ▲                                                              │
                                    └──────────────────────── prioritized fix list ◄───────────────┘
```
You stay the **orchestrator**. Each agent's output is an input you review before you pass it to the next agent.

## Skills that each agent typically uses
| Agent | Skills (`../.claude/skills/`) |
|---|---|
| spec-analyst | story-to-acceptance-criteria, estimate-story |
| architect | design-rest-endpoint |
| backend-dev | design-rest-endpoint, write-flyway-migration, write-unit-tests |
| frontend-dev | write-unit-tests |
| qa-engineer | write-unit-tests, story-to-acceptance-criteria |
| devops-engineer | dockerize-service, github-actions-pipeline |
| security-reviewer | security-review-checklist |
| code-reviewer | security-review-checklist |

The skills are plain markdown too. In a tool without native skill support, paste the `SKILL.md` body, or say "follow `capstone/.claude/skills/<name>/SKILL.md`".
