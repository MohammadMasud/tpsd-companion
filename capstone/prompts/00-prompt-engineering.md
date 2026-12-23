# 00: Prompt engineering for this project

> Book: Ch 1, "Prompt Engineering", "Vibe Coding" and "Spec Driven Development (SDD)".
> *"The difference is clarity, constraints, and completeness."*

A well-built prompt has four parts (Ch 1):

| Part | Question it answers | Example from this capstone |
|---|---|---|
| **Role** | Who should the AI act as? | "You are a senior Spring Boot engineer." |
| **Context** | What problem is being solved, and where is the truth? | "Task Manager. The source of truth is `specs/01-product-spec.md` and `specs/02-openapi.yaml`." |
| **Constraints** | Which technologies, rules and limits apply? | "Java 21, Spring Boot 3.3, layered, DTOs, BCrypt, 404 for another user's task." |
| **Output expectations** | What format, what files, how much detail? | "Give the files, then the commands you ran, then the open questions." |

In this repo we add a fifth part, **Verification**: *how will the agent (and you) know the result is right?* For example, "Run `mvn -B verify` and report the results."

---

## Example 1: login (from the book)

### ❌ Weak
```
Create a login system
```
*Why it fails:* there is no stack, no security requirements, no output format and no definition of done. The agent guesses everything, and every guess is a place where the result can drift from what you meant.

### ✅ Strong (the book's version, adapted to this spec)
```
You are a senior backend engineer.
Create a secure login system using Spring Boot (Java 21, Spring Boot 3.3).
Requirements:
- JWT-based authentication (stateless; secret from env APP_JWT_SECRET; expiry APP_JWT_EXPIRATION_MINUTES, default 60)
- Password hashing using BCrypt
- POST /api/auth/register and POST /api/auth/login exactly as in specs/02-openapi.yaml
- Input validation (username 3–50, password 8–100)
- Proper HTTP status codes (201, 200, 400 with fieldErrors, 401, 409)
Provide:
- controller
- service layer
- security configuration
- explanation of design decisions
```
> Change from the book: the book's version mentions "logout and refresh token endpoints". In this spec, refresh tokens are **out of scope for v1**, and logout happens on the client (the token is discarded). Your prompt must follow your spec, not a generic template.

### ⭐ Strongest (spec-anchored, verifiable)
```
Role: senior Spring Boot security engineer.
Context: capstone/ Task Manager. Source of truth: specs/01-product-spec.md (FR-1, FR-2, NFR-1, NFR-2, US-1, US-2)
and specs/02-openapi.yaml (/api/auth/*). Follow AGENTS.md conventions.
Task: implement registration and login.
Constraints:
- Response body AuthResponse {token, tokenType:"Bearer", expiresIn (seconds), username}.
- Duplicate username → 409; bad credentials → 401 with the same message whether or not the user exists.
- Errors use the NFR-2 ErrorResponse shape via one @RestControllerAdvice.
- No secrets in code; no refresh tokens (out of scope).
Output: a short plan first (wait for my OK), then the files, then tests for every US-1/US-2 acceptance criterion.
Verification: run `mvn -B verify`; paste the test summary and the JaCoCo line coverage. List anything you could not verify.
```

---

## Example 2: a task list (vibe coding versus SDD)

### ❌ Vibe-only
```
Make a page that shows my tasks
```
### ✅ Spec-anchored
```
You are a senior React + TypeScript engineer.
Implement the task list page for US-4 in frontend/src/pages/TasksPage.tsx.
- Data: GET /api/tasks via services/taskService.ts (types from specs/02-openapi.yaml: Task, TaskStatus).
- Controls: status filter (All, TODO, IN_PROGRESS, DONE) and sort (dueDate|createdAt, asc|desc) → query params.
- States: loading spinner, empty state, error alert (show ErrorResponse.message).
- Highlight overdue tasks (task.overdue) with an icon + text, not color only.
- MUI components; no direct axios in the component.
- Tests: Vitest + React Testing Library for filter change → service called with status=TODO.
Run `npm run lint && npm test -- --run && npm run build` and report results.
```

---

## Example 3: debugging

### ❌ Weak
```
login doesn't work fix it
```
### ✅ Strong (the iteration-cycle prompt from Ch 1)
```
The Spring Boot backend compiles, but authenticated requests return 403 after login.
Context:
- JWT token is generated successfully at login
- Authorization header is being sent as Bearer token
- Security config uses Spring Security 6 (SecurityFilterChain bean)
- Custom JWT filter is registered
Task:
Review the likely causes and propose a fix.
Then show the corrected SecurityConfig and JWT filter code.
Explain what was wrong.
Add a regression test that fails before the fix.
```

---

## Prompting patterns you will use in this capstone
| Pattern | When | Example |
|---|---|---|
| **Role-based** | Every prompt | "Act as the qa-engineer described in agents/qa-engineer.md" |
| **Zero-shot** | Simple, well-specified tasks | "Add `@Size(max=2000)` to description in TaskRequest" |
| **Few-shot** | When you need a consistent style | Paste one existing test, then ask for five more like it |
| **Plan first, then act** | Multi-file changes | "Analyze first. Do not change files yet. Propose a plan." |
| **Chain of prompts** | The whole capstone | spec → architecture → backend → frontend → tests → docker → CI → AWS → review |
| **Iterative refinement** | Vibe coding (Phase 4) | "Add filtering" → "Improve validation" → "Optimize for 1,000 tasks" |

## Learn more (from the book)
Paste this into your favorite GenAI tool:
```
You are a senior AI engineer.
Teach me Prompt Engineering for software development.
My level: [beginner/intermediate/advanced]
My goal: [e.g., coding, system design, productivity]
Cover:
1. What prompt engineering is and why it matters
2. Key prompting types with examples: Zero-shot, Few-shot, Chain-of-thought, Role-based, Iterative/refinement
3. Good vs bad prompts (with examples)
4. How to use prompts for: Code generation, Debugging, Refactoring
5. How to chain prompts for real workflows
6. Three practical exercises to practice
Keep it practical and focused on real-world development.
```
Reference: https://www.promptingguide.ai/

## Exercise
Take any one-line prompt you have used this week. Rewrite it with Role, Context, Constraints, Output and Verification. Run both versions on the same task and compare the diffs. Record the result in your retrospective (see `../docs/sdd-walkthrough.md`).
