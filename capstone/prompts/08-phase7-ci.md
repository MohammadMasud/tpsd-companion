# Phase 7: Continuous Integration

**Agent:** `devops-engineer` · **Skill:** `github-actions-pipeline` · **Output:** `../.github/workflows/capstone-ci.yml` · **Tag:** `phase-7-ci`

> Source: Ch 1, Step 6 "Prompt (CI/CD Pipeline)" and the Phase 2 DevOps Agent ("GitHub Actions CI pipeline"). See also Ch 9, which covers CI quality gates.

## Prompt from the book (adapted)
```
Create a GitHub Actions pipeline for:
- Building backend and frontend
- Running tests
- Building Docker images
- Deploying to AWS

Include YAML configuration.
```
> In this repo, CI (build, test and image build) and CD (deploy) are **separate** workflows. CD runs only when triggered by hand. That way a pull request can never deploy, and you can run CI without an AWS account.

## Stronger version
```
Act as agents/devops-engineer.md and use the github-actions-pipeline skill.
Create .github/workflows/capstone-ci.yml at the REPO ROOT (the app lives in capstone/).
- Triggers: push and pull_request, paths: capstone/** and the workflow file itself.
- permissions: contents: read; concurrency cancels superseded runs.
- Job backend: working-directory capstone/backend; setup-java@v4 temurin 21 with Maven cache; `mvn -B verify`
  (Testcontainers works on ubuntu-latest); upload target/site/jacoco as artifact (always).
- Job frontend: working-directory capstone/frontend; setup-node@v4 Node 20, npm cache keyed on capstone/frontend/package-lock.json;
  npm ci → npm run lint → npm test -- --run → npm run build.
- Job docker: needs [backend, frontend]; buildx; build capstone/backend and capstone/frontend images with push: false,
  tags taskmanager-backend:${{ github.sha }} / taskmanager-frontend:${{ github.sha }}, GitHub Actions cache.
Verify with actionlint (docker run --rm -v "$PWD:/repo" -w /repo rhysd/actionlint:latest).
```

## What to check in the output
- [ ] `actionlint` reports no errors.
- [ ] Every `run:` step runs in the right directory. Check `defaults.run.working-directory` on each job.
- [ ] Changing only `labs/**` does **not** trigger capstone CI (the path filter works).
- [ ] The Docker job waits for both test jobs (`needs:`), so a red build never produces images.
- [ ] There is no `continue-on-error` on tests, and coverage is enforced by `mvn verify` (JaCoCo rule), not just reported.
- [ ] The JaCoCo artifact is downloadable from the run's summary page.
- [ ] Open a PR that breaks a test on purpose, and check that CI goes red. Then fix it.

```bash
git add ../.github && git commit -m "Phase 7: CI pipeline" && git tag phase-7-ci
```
