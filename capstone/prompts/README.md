# Prompts: the capstone as a chain of focused prompts

> *"Professional work is not one prompt. It is a chain of focused prompts that simulate how real engineering happens."* (Book, Ch 1)

Each file covers one phase of [Build it yourself the agentic way](../README.md#build-it-yourself-the-agentic-way). Each one contains:
1. **The prompt from the book**, adapted to this spec. The source section is cited, and so are the changes (for example, Java 17 → 21, Jest → Vitest, no refresh tokens).
2. **A stronger version** with role, spec anchoring, explicit constraints, output format and a verification step.
3. **What to check in the output**: the review checklist you, the orchestrator, run before you accept the result.

| File | Phase | Agent(s) | Git tag |
|---|---|---|---|
| [00-prompt-engineering.md](00-prompt-engineering.md) | Before you start: weak vs strong prompts | any | none |
| [01-phase0-spec.md](01-phase0-spec.md) | 0 Spec | spec-analyst | `phase-0-spec` |
| [02-phase1-architecture.md](02-phase1-architecture.md) | 1 Architecture | architect | `phase-1-architecture` |
| [03-phase2-backend.md](03-phase2-backend.md) | 2 Backend | backend-dev | `phase-2-backend` |
| [04-phase3-frontend.md](04-phase3-frontend.md) | 3 Frontend | frontend-dev | `phase-3-frontend` |
| [05-phase4-iterate-vibe.md](05-phase4-iterate-vibe.md) | 4 Iterate / vibe | dev agents → qa → reviewer | `phase-4-iterate` |
| [06-phase5-tests.md](06-phase5-tests.md) | 5 Tests | qa-engineer | `phase-5-tests` |
| [07-phase6-docker.md](07-phase6-docker.md) | 6 Docker | devops-engineer | `phase-6-docker` |
| [08-phase7-ci.md](08-phase7-ci.md) | 7 CI | devops-engineer | `phase-7-ci` |
| [09-phase8-aws.md](09-phase8-aws.md) | 8 AWS | devops-engineer, security-reviewer | `phase-8-aws` |
| [10-phase9-review.md](10-phase9-review.md) | 9 Review | security-reviewer, code-reviewer | `phase-9-review` |

## How to use the prompts with different tools
- **Claude Code:** "Use the backend-dev subagent with the prompt in prompts/03-phase2-backend.md (Stronger version 2a)." The subagents live in `../.claude/agents/`.
- **Codex CLI:** run it from `capstone/` so it picks up `AGENTS.md`, then paste the stronger prompt.
- **Cursor or Copilot Chat:** open the role card from `../agents/` and the prompt file as context, then paste the prompt.
- **Any chat UI:** paste the role card, then the spec files, then the prompt. Copy the output into files yourself.

## The rules
1. **Spec first.** If the output disagrees with `specs/`, the output is wrong, or you change the spec on purpose.
2. **Run everything.** A prompt isn't done until its "What to check" list is ticked.
3. **Small steps.** Plan, then implement, then verify. One phase, one commit, one tag.
4. **Keep a retro.** Log every mistake an agent made and the prompt or spec change that fixed it.
