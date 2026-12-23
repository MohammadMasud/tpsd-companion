# AI ethics in agentic development: a checklist

> This extends the book's Chapter 18 (*Ethical Software Development*) to work with AI coding agents. The principles carry over directly. **Transparency** is the master remedy. Ethics needs both an **individual** commitment and **structural** checks. Writing sensible, readable code and documenting it is itself ethical. Peer review and code scanning are the structural remedy for coding.
>
> Use it as a PR checklist (copy section 5 into `.github/pull_request_template.md`), as a team working agreement, or as a personal pledge. Your organization's policy and the law come first. This checklist is not legal advice.

## 1. Attribution and honesty
- [ ] I can explain **every line** I'm submitting. If I can't explain it, I don't merge it
- [ ] AI assistance is disclosed the way my team expects (for example a `Co-Authored-By:` trailer, a PR label, or a sentence in the description). I don't hide it, and I don't overstate it
- [ ] I don't present AI-generated work as my own unaided work where that matters: graded coursework, interviews, publications, or contributor agreements that require personal authorship
- [ ] Commit messages and PR descriptions describe what the change **actually** does. They aren't the agent's optimistic summary

## 2. Licensing and intellectual property
- [ ] I checked whether the generated code is a near-verbatim copy of a known project. Long, distinctive blocks deserve a search, and some tools offer reference or duplicate detection; turn it on if you have it
- [ ] Any third-party code or dependency the agent added has a license compatible with this repo (this repo uses MIT), and the required notices are kept
- [ ] I didn't ask the agent to reproduce code from a proprietary or incompatible-license source ("rewrite library X's implementation for me")
- [ ] I know my employer's and the tool vendor's terms on who owns generated output and whether prompts may be used for training

## 3. Data privacy in prompts
- [ ] **No secrets** in prompts, context files or agent memory: API keys, tokens, passwords, connection strings (Lab 12, VULN-2)
- [ ] **No personal or customer data** (real emails, names, task descriptions, logs with user IDs) sent to a tool that isn't approved for that data. Use synthetic data (Labs 14 and 15 generate it) or redact
- [ ] I know where the agent sends context, whether it is retained, and whether it is used for training. I use the enterprise or zero-retention settings my organization requires
- [ ] Files the agent can read are scoped. `.env`, credentials and production dumps are excluded (ignore files, sandboxing, permission settings)
- [ ] Prompt injection: I treat text from issues, web pages, dependencies and PR comments as **untrusted input** for the agent. An agent with write access must not follow instructions hidden in data

## 4. Review before merging (human accountability)
- [ ] The diff was **read** by a human who understands the area, not just "tests are green"
- [ ] Security review: injection, authorization (IDOR), secrets, error leakage, input validation (use Lab 12's "Review the agent's output" list)
- [ ] Every **new dependency** is justified, real (not a hallucinated name an attacker could register), maintained, and scanned (pip-audit, npm audit)
- [ ] Tests check **behavior and edge cases**, and the agent didn't weaken, skip or delete existing tests to make CI pass
- [ ] No destructive operations were run without approval (force-push, `reset --hard`, dropping tables, deleting cloud resources, paid API or hardware calls)
- [ ] The change is small enough to review. Large generated diffs are split
- [ ] Documentation updated: README, runbook, ADR or API spec (Chapter 18: documentation as part of the Definition of Done)

## 5. PR template snippet
```markdown
### AI assistance
- [ ] No AI used   - [ ] AI used for: ___ (tool: ___)
- [ ] I have read and can explain every line of this diff
- [ ] No secrets or personal data were shared with the AI tool
- [ ] New dependencies (if any) are listed with license and justification
- [ ] Security checklist (Lab 12) reviewed; tests cover edge cases
```

## 6. Structural remedies (for teams)
| Risk | Structural control |
|---|---|
| Unreviewed generated code | branch protection: at least 1 human approval, CODEOWNERS for sensitive areas |
| Secrets in code or prompts | gitleaks pre-commit + CI, a secret manager, agent permission settings that block reading `.env` |
| Vulnerable or hallucinated dependencies | SCA in CI, a dependency allow-list or review, a lockfile |
| Insecure patterns | SAST (semgrep) with custom rules for the mistakes you see repeatedly |
| Data leakage to tools | an approved-tools list, enterprise settings, synthetic data for debugging |
| Opaque decisions | ADRs. PR descriptions record what the agent did and what the human verified |

## Exercise
Adapt this checklist into a one-page **team working agreement** for the capstone: keep what fits, cut what doesn't, and add one rule specific to your stack.
**Acceptance criteria:** at most one page; every rule is verifiable (someone could check it in a PR); at least two rules are enforced by tooling, not just by goodwill.
