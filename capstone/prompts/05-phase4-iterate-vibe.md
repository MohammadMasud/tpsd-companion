# Phase 4: Iterate (vibe coding in action)

**Agents:** `backend-dev` / `frontend-dev` → `qa-engineer` → `code-reviewer` · **Tag:** `phase-4-iterate`

> Source: Ch 1, Step 4 "Iterative Improvement (Vibe Coding in Action)" (the bug-fix and enhancement prompts), "A Concrete Iteration Cycle" (the 403 debug prompt and the regression-test prompt), and the "Vibe Coding" follow-up chain.
> *"A beginner mistake is to expect perfection from the first prompt. A strong developer embraces iteration."*

The cycle you practice here is **prompt → generate → validate → test → review**. Run the app, find something wrong or missing, and loop. For ready-made broken scenarios, see [`../debug-labs/`](../debug-labs/).

## Prompts from the book (adapted)

### Bug fix
```
The login API returns 401 even with correct credentials.

Here is the code: [paste AuthController, AuthService, SecurityConfig, JwtService]

Analyze and fix:
- Authentication flow
- JWT token generation and validation
- Spring Security configuration
```

### Debug with a focused prompt (the iteration cycle, Step 4)
```
The Spring Boot backend compiles, but authenticated requests return 403 after login.

Context:
- JWT token is generated successfully at login
- Authorization header is being sent as Bearer token
- Security config uses Spring Security
- Custom JWT filter is registered

Task:
Review the likely causes and propose a fix.
Then show the corrected SecurityConfig and JWT filter code.
Explain what was wrong.
```

### Regression tests (the iteration cycle, Step 5, for qa-engineer)
```
Add backend tests to verify:
- login returns JWT on valid credentials
- secured endpoint rejects missing token
- secured endpoint accepts valid token
- invalid token returns unauthorized
```

### Enhancement
```
Improve the task dashboard UI:
- Add filtering by status
- Add sorting by due date
- Add loading indicators
- Improve responsiveness
```

### The vibe chain (each prompt builds on the last)
```
1. Add filtering by status
2. Improve error handling and validation
3. Optimize performance for large datasets (NFR-6: p95 < 300 ms at 1,000 tasks/user)
```

## Stronger version (a bug-fix template you can reuse)
```
Role: act as agents/backend-dev.md.
Symptom: <exact observed behavior, e.g. GET /api/tasks returns 403 with a valid token>.
Expected (spec): <requirement ID + expected behavior, e.g. NFR-1: authenticated → 200; unauthenticated → 401 JSON>.
Reproduction:
  curl -i -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"username":"ann","password":"password1"}'
  curl -i localhost:8080/api/tasks -H "Authorization: Bearer $TOKEN"
Evidence: <log lines / stack trace / failing test output>.
Files likely involved: <list>.
Steps:
1. List the top 3 hypotheses ranked by likelihood, with how to confirm each. Do not edit yet.
2. Write a failing regression test that reproduces the symptom.
3. Apply the smallest fix. Explain the root cause in two sentences.
4. Run `mvn -B verify`; paste results. Confirm the new test failed before and passes after.
Constraints: do not weaken security (no permitAll on /api/tasks/**), do not touch unrelated files.
```

## What to check in the output
- [ ] The agent explained the **root cause**, not only a patch. Can *you* explain it?
- [ ] A regression test exists, and it fails if you revert the fix (try it: `git stash` the fix and run the tests).
- [ ] The fix is minimal: the diff touches only the files involved.
- [ ] Security wasn't weakened to make the symptom go away.
- [ ] For enhancements: the spec was updated first if the behavior is new (for example, priority → FR-8, plus a migration).
- [ ] Write down what the agent got wrong and how you corrected it. This retrospective is a portfolio artifact (Ch 1).

```bash
git commit -am "Phase 4: fix <bug> + regression test" && git tag phase-4-iterate
```
