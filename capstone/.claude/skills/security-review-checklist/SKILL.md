---
name: security-review-checklist
description: Systematic security review of a change or the whole capstone (JWT auth, authorization/ownership, input validation, secrets, CORS, headers, dependencies, containers, Terraform). Produces severity-ranked findings with file:line evidence. Use after auth/input/config/infra changes or before release.
---

# Skill: security review checklist

> Book: Ch 1, "Agents and Skills": *Reviewing code for security concerns*. The iteration cycle, Step 6 ("common Spring Security mistakes... token handling risks"). See also Ch 12 (Secure SDLC) and `labs/ch12-secure-sdlc/`.

## Steps
1. **Scope it.** `git diff --stat`, or the list of files. Note which trust boundaries the change touches (browser ↔ API, API ↔ DB, CI ↔ AWS).
2. **Run quick automated checks** (if they are available):
   - secrets: `grep -rnEi "(password|secret|api[_-]?key|AKIA[0-9A-Z]{16})\s*[:=]" --exclude-dir={node_modules,target,.git} .`
   - frontend dependencies: `cd frontend && npm audit --omit=dev`
   - Terraform: `docker run --rm -v "$PWD/infra/terraform:/src" aquasec/tfsec /src` (optional)
3. **Go through the checklist** and mark each line ✅, ❌ (a finding) or N/A.

### Authentication (NFR-1)
- [ ] Passwords use BCrypt (`BCryptPasswordEncoder`). There is no plaintext or reversible encoding.
- [ ] The JWT is signed with HS256 or stronger, the key comes from `APP_JWT_SECRET` (base64, ≥ 256 bits), and the algorithm is fixed when parsing.
- [ ] `exp` is set and enforced (60 minutes by default). Expired, tampered and malformed tokens return **401**, not 500.
- [ ] A failed login does not reveal whether the username exists (same 401 message for both cases).
### Authorization
- [ ] `/api/auth/**` is public, `/api/tasks/**` is authenticated, and `/actuator/health` is the only public actuator endpoint.
- [ ] Every repository call for tasks includes the current user's id. Another user's id returns **404** (FR-6). Test it.
- [ ] The user id comes from the token principal, **never** from the request body or a query parameter.
### Input and output
- [ ] Bean Validation runs on every request DTO (`@Valid`), and the limits match the spec.
- [ ] The `sort` parameter is allow-listed. There is no string-built JPQL or SQL.
- [ ] Errors use the NFR-2 shape, with no stack traces, SQL or class names. Logs contain no passwords or tokens.
- [ ] The frontend uses no `dangerouslySetInnerHTML` with user content.
### Configuration and transport
- [ ] CORS origins come from `APP_CORS_ALLOWED_ORIGINS`, and there is no `*` with credentials.
- [ ] CSRF is disabled **only because** the API is stateless and uses bearer tokens (no cookies). This is documented.
- [ ] nginx sets security headers (`X-Content-Type-Options`, `X-Frame-Options` or CSP `frame-ancestors`, `Referrer-Policy`).
- [ ] `.env` is gitignored, `.env.example` holds only dev values, and there are no real secrets in the repo history.
### Containers, CI and infra
- [ ] Containers run as non-root with minimal images and pinned versions.
- [ ] CI uses `permissions: contents: read`, the deploy uses OIDC, and there are no long-lived AWS keys.
- [ ] RDS has `publicly_accessible = false`, sits in private subnets and is encrypted. Its security group allows 5432 only from the backend's security group.
- [ ] The S3 bucket blocks all public access and allows reads only through CloudFront OAC. CloudFront redirects to HTTPS.
- [ ] EC2 requires IMDSv2, has no port 22 open (SSM Session Manager instead), and has a least-privilege instance role. Secrets are in SSM SecureString.
4. **Rate the severity:** Critical (exploitable remotely and exposes data or accounts) › High › Medium › Low › Info.
5. **Recommend the smallest fix** for each finding, and a test that proves it.

## Output format
```markdown
## Security review: <scope>   (date, reviewer agent)
| # | Severity | Finding | Evidence (file:line) | Fix | Test |
|---|---|---|---|---|---|
### Verified OK
- ...
### Not reviewed / needs human
- ...
```
