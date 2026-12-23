# Phase 9: Review

**Agents:** `security-reviewer` → `code-reviewer` · **Skill:** `security-review-checklist` · **Output:** a review report, a prioritized fix list and a retrospective · **Tag:** `phase-9-review`

> Source: Ch 1, Phase 2 "Review Agent" and iteration-cycle Step 6 ("Review the authentication implementation for correctness, common Spring Security mistakes, production readiness, token handling risks").
> *"Do not think: 'If the code runs, it is done.' Think: 'If the code runs, passes tests, meets requirements, and can be deployed safely, then it is getting close.'"*

## Prompts from the book (adapted)

### Review Agent
```
You are a senior software reviewer.
Review the generated backend, frontend, tests, and deployment assets.
Identify:
- correctness issues
- missing edge cases
- security concerns
- maintainability risks
- production readiness gaps
Then provide a prioritized fix list.
```

### Focused auth review
```
Review the authentication implementation for:
- correctness
- common Spring Security mistakes
- production readiness
- token handling risks
```

## Stronger version
Run these as two separate subagents, so the second reviewer is not anchored on the first one's conclusions.

**9a: Security (read-only)**
```
Act as agents/security-reviewer.md and apply the security-review-checklist skill to the whole capstone:
backend/ (auth, authorization, validation, error handling, config), frontend/ (token storage, XSS sinks, API usage),
Dockerfiles, docker-compose.yml, infra/terraform/, and ../.github/workflows/capstone-*.yml.
Output the findings table with severity and file:line evidence, a "Verified OK" list, and "Not reviewed".
Do not edit any file.
```
**9b: Code review (read-only)**
```
Act as agents/code-reviewer.md. Review the capstone against specs/01-product-spec.md, specs/02-openapi.yaml
and the Definition of Done in AGENTS.md.
1. Run `cd backend && mvn -B verify` and `cd frontend && npm ci && npm run lint && npm test -- --run && npm run build`.
2. For every FR, NFR and US acceptance criterion, mark ✅/❌ with evidence (file or test name).
3. Output: Verdict, Must fix / Should fix / Nice to have (each with file:line and suggested fix), commands + results.
Do not edit any file.
```
**9c: Fix loop**
```
Here is the prioritized fix list from review: <paste Must-fix items>.
Act as the relevant dev agent. Fix them one at a time, each with a regression test, running the build after each.
```
**9d: Retrospective (you write it, and the agent can help structure it)**
```
Help me write docs/retro.md for this capstone: what each agent got wrong, how I detected it (test, review, manual run),
how I corrected the prompt or spec, and what I would put in AGENTS.md next time so it doesn't recur.
```

## What to check in the output
- [ ] Every finding has evidence (`file:line`) and a concrete fix. Reject vague findings.
- [ ] The reviewer actually **ran** the build and tests and pasted the results.
- [ ] Every requirement ID has a ✅ or ❌. Fix the ❌ items before you tag the release.
- [ ] Every must-fix item is closed and has a regression test.
- [ ] `docs/retro.md` exists. In Ch 1's words, the retrospective on *"what the agents got wrong and how you corrected them"* is the most valuable portfolio artifact.

```bash
git add . && git commit -m "Phase 9: review fixes + retrospective" && git tag phase-9-review
```
