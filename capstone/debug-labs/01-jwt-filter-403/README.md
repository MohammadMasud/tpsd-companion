# Lab 01: "I'm logged in, but every request returns 403"

The book's Chapter 1 bug-fix case: authentication *looks* fine, but authenticated requests are rejected because the JWT filter is miswired.

## Symptom
- `POST /api/auth/register` and `POST /api/auth/login` work and return a token.
- Every call with `Authorization: Bearer <that token>` to `/api/tasks/**` returns **403 Forbidden** with `{"status":403,"error":"Forbidden","message":"Access denied",...}`.
- The frontend shows "Access denied" right after a successful login.
- `TaskControllerTest` fails: `validTokenIsAccepted` expects 200 and gets 403, and so do the other tests that send a valid token.

## Apply
```bash
cd capstone
git apply debug-labs/01-jwt-filter-403/break.patch
(cd backend && ./mvnw -B test -Dtest=TaskControllerTest)
```

Reproduce by hand (with the stack running, `docker compose up --build`):
```bash
TOKEN=$(curl -s localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"lab01","password":"password123"}' | jq -r .token)
curl -i localhost:8080/api/tasks -H "Authorization: Bearer $TOKEN"     # HTTP/1.1 403
```

## Hint
<details><summary>Show hint 1</summary>

403 is not 401. Spring Security answers **401** when it thinks you are *not authenticated* and **403** when you *are* authenticated but not *allowed*. Which of those does Spring Security believe here, and why? Look at what `Authentication.isAuthenticated()` returns for the object that the filter puts into the `SecurityContext`.
</details>

<details><summary>Show hint 2</summary>

`UsernamePasswordAuthenticationToken` has two constructors, and they do different things. Read their Javadoc.
</details>

## Debugging prompt (book style)
```
Context:
Spring Boot 3.3 REST API with stateless JWT auth (jjwt 0.12, Spring Security 6). Login returns a valid
token. The token is verified in JwtAuthenticationFilter (a OncePerRequestFilter registered with
addFilterBefore(..., UsernamePasswordAuthenticationFilter.class)) and SecurityConfig requires
authentication for /api/tasks/**. Errors use a JSON shape written by RestAuthenticationEntryPoint (401)
and RestAccessDeniedHandler (403).

Problem:
After a successful login, every request to /api/tasks with "Authorization: Bearer <token>" returns 403
Forbidden ("Access denied"). I expected 200. JwtServiceTest passes, so the token itself is valid.
TaskControllerTest.validTokenIsAccepted fails with 403.

Here is the code:
[paste JwtAuthenticationFilter.java and SecurityConfig.java]

Analyze and fix:
- The authentication flow through the filter chain (filter → SecurityContext → AuthorizationFilter →
  ExceptionTranslationFilter)
- JWT token validation and how the Authentication object is built
- Spring Security configuration

Explain what was wrong: why did Spring Security answer 403 rather than 401, and which line caused it?
Keep the fix minimal, don't weaken any security rule, and show me the test that proves the fix.
```

## What a good fix looks like
- One line changes in `JwtAuthenticationFilter`. No new `permitAll()`, and no change to `SecurityConfig`.
- The agent can explain that the 2-argument constructor creates an **unauthenticated** token, so `AuthorizationFilter` denies access. Because that token is not anonymous, `ExceptionTranslationFilter` routes the failure to the **access denied handler (403)** instead of the entry point (401).
- `TaskControllerTest` is green again.

**Stretch:** ask the agent for the *other* classic ways this filter gets miswired (it is never added to the chain, it is registered twice as a servlet filter, it strips `"Bearer"` without the space, or it never calls `SecurityContextHolder.setContext`). Ask which status code each one produces, and which existing test would catch it.
