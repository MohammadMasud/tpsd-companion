---
name: github-actions-pipeline
description: Create or modify GitHub Actions CI/CD workflows for this monorepo (path filters, working-directory, Java 21 Maven + JaCoCo, Node 20 lint/test/build, Docker builds, optional OIDC deploy to AWS). Use when adding a pipeline, a quality gate, or fixing CI.
---

# Skill: GitHub Actions pipeline

> Book: Ch 1, Step 6 "Prompt (CI/CD Pipeline)" and "Agents and Skills": *Generating a CI pipeline*. See also Ch 9 (CI quality gates) and `labs/ch09-ci-quality-gates/`.

## Steps
1. **Location.** Workflows live at the **repo root** in `.github/workflows/`, and the app lives in `capstone/`. So:
   - trigger with `paths: ['capstone/**', '.github/workflows/capstone-*.yml']`
   - set `defaults.run.working-directory: capstone/backend` (or `capstone/frontend`) per job
   - give cache paths relative to the root: `cache-dependency-path: capstone/frontend/package-lock.json`
2. **Jobs** (run in parallel where they are independent, and gate where they are not):
   - `backend`: `actions/setup-java@v4` (temurin 21, `cache: maven`) → `mvn -B verify` → upload `target/site/jacoco/` with `actions/upload-artifact@v4` (`if: always()`).
   - `frontend`: `actions/setup-node@v4` (20, `cache: npm`) → `npm ci` → `npm run lint` → `npm test -- --run` → `npm run build`.
   - `docker`: `needs: [backend, frontend]` → `docker/setup-buildx-action` → `docker/build-push-action` with `push: false` for each image.
3. **Least privilege:** `permissions: contents: read` at the top level. Add `id-token: write` only in the deploy job.
4. **Concurrency:** `concurrency: { group: ${{ github.workflow }}-${{ github.ref }}, cancel-in-progress: true }`.
5. **Deployment is a separate workflow.** Use `workflow_dispatch` (with a manual approval through `environment:`) and AWS OIDC (`aws-actions/configure-aws-credentials@v4` with `role-to-assume`). **Never** store `AWS_ACCESS_KEY_ID` secrets.
6. **Quality gates:** fail the build on test failure, on JaCoCo below 70% (enforced in `pom.xml`, so CI just runs `verify`) or on a lint error. Never use `continue-on-error` for tests.
7. **Verify locally:** `docker run --rm -v "$PWD:/repo" -w /repo rhysd/actionlint:latest`, or `python3 -c "import yaml,sys; yaml.safe_load(open(sys.argv[1]))" file.yml`.

## Output format
The workflow YAML (commented), then a table of jobs (name, trigger, needs, what fails it), then the secrets and variables required (name, purpose, where to set them), then the verification output.
