# ADR 0001: Stateless JWT bearer authentication

- **Status:** Accepted
- **Date:** 2026-12
- **Spec:** FR-2, NFR-1 · **Book:** Ch 1 (architecture prompt: "Multi-user support with authentication"; strong prompt: "JWT-based authentication, password hashing with BCrypt"), Ch 12

## Context
The API serves a browser SPA and must be horizontally scalable (more than one backend instance behind CloudFront or a load balancer) without sticky sessions or a shared session store. Every `/api/tasks/**` call must be authenticated, and the user identity must be available to scope queries by owner (FR-6).

## Decision
- On login or registration, issue a **signed JWT (HS256)** whose subject is the user. It expires after `APP_JWT_EXPIRATION_MINUTES` (60 by default). The key is `APP_JWT_SECRET`, at least 256 bits and base64-encoded, supplied by the environment or SSM.
- The client sends `Authorization: Bearer <token>`. A `OncePerRequestFilter` verifies the signature and expiry and populates the `SecurityContext`.
- Spring Security runs with `SessionCreationPolicy.STATELESS`. CSRF protection is disabled **because** no cookies carry credentials. An unauthenticated request returns **401** with the NFR-2 JSON body.
- Passwords are hashed with **BCrypt**.

## Consequences
- ✅ Any backend instance can validate any request. Scaling out needs no shared state.
- ✅ The design is simple and widely understood, and it is easy to test with MockMvc.
- ⚠️ A token **can't be revoked** before it expires. Mitigations are the short TTL and rotating the secret (which logs everyone out).
- ⚠️ The SPA keeps the token in `localStorage`, where XSS could read it. Mitigations are React's escaping, the CSP and security headers, and no HTML injection sinks.
- ⚠️ The secret is a high-value credential. It lives only in env, `.env` (dev) or SSM SecureString, and is never committed.

## Alternatives considered
- **Server-side sessions with a cookie:** easy revocation, but it needs sticky sessions or Redis, plus CSRF protection. Rejected for v1 for simplicity and statelessness.
- **An OAuth2 or OIDC provider (Cognito, Keycloak):** best for production SSO, but heavy for a learning capstone. A good extension exercise.
- **Refresh tokens in httpOnly cookies:** better UX and security, but **out of scope for v1** according to the spec (§9). It is listed as an exercise.
