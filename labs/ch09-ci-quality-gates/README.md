# Lab 09: CI quality gates with JaCoCo, SonarQube, Jenkins and GitHub Actions

## Book chapter(s) and section(s)

- **Chapter 9, *Build, Deployment, and Infrastructure*:**
  - **"Configuration Management":** what works for one person doesn't work for a team. You need a version management tool to handle each other's changes, and a build tool (Ant or Maven) to build in a repeatable way and manage dependencies. Choose Maven when dependencies are complex and shared across projects.
  - **"Continuous Integration":** CI builds the code so that working software is always available, and checks that the codebase meets the code quality and unit-testing policy. Builds often run overnight, and the report goes to the team by e-mail or on a dashboard.
  - **"Java Code Coverage (JaCoCo)"**, **"Sonar"** (a Quality Gate catches newly introduced issues) and **"Jenkins"** (an open-source automation server).
  - **"Dev Ops":** source code management, CI automation (for example Jenkins integrated with Sonar to watch quality, coverage and vulnerabilities), and continuous monitoring.
- **Chapter 2, "Why the development of Unit Tests should go in parallel":** the author considers **80% coverage the minimum** for production code. Less than that gives "a false sense of code stability", and 100% "may not be cost-effective". That 80% is the gate in this lab.
- **Chapter 2, "Best practices"**, #12: never hard-code the deployment infrastructure, and use logical names. See `AppConfig`.

## Learning goals

1. Explain CI and configuration management in the book's terms, and map them to concrete files: `pom.xml`, `Jenkinsfile` and a workflow YAML.
2. Configure **JaCoCo** to produce a coverage report *and* to **fail the build** below 80% line and 70% branch coverage.
3. Run **SonarQube** locally, analyze the project, and read its Quality Gate.
4. Read a declarative **Jenkinsfile** and its **GitHub Actions** equivalent side by side.
5. Watch a quality gate do its job: delete a test, see the build fail, and restore it.
6. Keep environment-specific settings out of code, so one artifact runs everywhere.

## Prerequisites

- Java 21 and Maven 3.9, or Docker.
- Docker with Docker Compose, for SonarQube (optional, exercise 4).
- Basic Git. Chapter 4's lab covers branching and pull requests.

## What's inside

```
pom.xml                        JaCoCo: prepare-agent, report and check (LINE ≥ 0.80, BRANCH ≥ 0.70); Sonar properties
src/main/java/…/ch09/          TaskValidator, DashboardCalculator, AppConfig (the code under test)
src/main/resources/app.properties   version-controlled defaults, overridden by environment variables
src/test/java/…/ch09/          one test class per production class
sonar-project.properties       settings for the sonar-scanner CLI
docker-compose.sonar.yml       a local SonarQube server, plus a scanner service
Jenkinsfile                    declarative pipeline: checkout → build/test/coverage gate → Sonar → Quality Gate → notify
ci-examples/github-actions-ci.yml   the same pipeline in GitHub Actions (an EXAMPLE, not active)
```

## How to run

```bash
cd labs/ch09-ci-quality-gates
mvn verify            # compile, 17 tests, JaCoCo report and the JaCoCo coverage gate
open target/site/jacoco/index.html      # macOS (xdg-open on Linux, start on Windows)
```

Docker alternative:

```bash
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B verify
```

A passing build ends with:

```
[INFO] --- jacoco:0.8.12:check (check) @ ch09-ci-quality-gates ---
[INFO] All coverage checks have been met.
[INFO] BUILD SUCCESS
```

## CI and configuration management, in the book's terms

| Book concept | In this lab |
|---|---|
| *Version management tool* | Git: every file here, including the pipeline definitions, is versioned with the code |
| *Build management tool for a repeatable build* | `pom.xml`: the same `mvn verify` runs on your laptop, in Jenkins and in GitHub Actions |
| *Codebase conformant to the unit testing policy* | Surefire runs the tests, and `jacoco:check` enforces the 80% policy |
| *Code quality policy* | The SonarQube Quality Gate (issues, duplication and coverage on new code) |
| *Built overnight, report shared with the team* | `cron('H 2 * * *')` in the Jenkinsfile and `schedule:` in the Actions example, with `post { failure { mail ... } }` |
| *Never hard-code deployment infrastructure* | `app.properties` holds defaults and logical names (`tasks-db`). Environment variables override them per environment. |

**Jenkins vs. GitHub Actions, stage by stage:**

| Jenkinsfile | `ci-examples/github-actions-ci.yml` |
|---|---|
| `agent { docker { image 'maven:3.9-eclipse-temurin-21' } }` | `runs-on: ubuntu-latest` and `actions/setup-java@v4` |
| `triggers { pollSCM(...); cron('H 2 * * *') }` | `on: push / pull_request / schedule` |
| `stage('Checkout') { checkout scm }` | `actions/checkout@v4` |
| `stage('Build, test and coverage gate') { sh 'mvn verify' }` | `run: mvn -B -ntp verify` |
| `withSonarQubeEnv(...) { sh 'mvn sonar:sonar' }` + `waitForQualityGate` | `mvn sonar:sonar -Dsonar.qualitygate.wait=true` |
| `post { always { junit ...; archiveArtifacts ... } }` | `actions/upload-artifact@v4` |
| `post { failure { mail ... } }` | Built-in e-mail to the person who pushed, or a Slack step |
| `options { timeout(...); disableConcurrentBuilds() }` | `timeout-minutes` and `concurrency:` |

The repository's *real* workflow for all Java labs is [`.github/workflows/labs-java.yml`](../../.github/workflows/labs-java.yml).

## Exercises

1. **Read the gate.** Run `mvn verify` and open `target/site/jacoco/index.html`.
   *Acceptance criteria:* you can state the current line and branch coverage, and point to one line in the report that is red or yellow (if there is one) or explain why there isn't.

2. **Make the gate fail by deleting a test.** Move the validator tests out of the project and build again:
   ```bash
   mv src/test/java/com/tpsd/labs/ch09/TaskValidatorTest.java /tmp/
   mvn clean verify
   ```
   Use `clean` so that no compiled test classes or coverage data are left over from an earlier run. A CI server always starts from a clean checkout.
   *Acceptance criteria:* the build fails at `jacoco:check` with a message like `Rule violated for bundle ch09-ci-quality-gates: lines covered ratio is 0.54, but expected minimum is 0.80` (and a similar line for branches, 0.44 against 0.70). You can explain why *all the remaining tests still pass* and the build fails anyway. Restore the file (`mv /tmp/TaskValidatorTest.java src/test/java/com/tpsd/labs/ch09/`) and confirm the build is green.

3. **Partial deletion: the honest gap.** Delete only `reportsEveryProblemAtOnce` and `rejectsDueDateTooFarAhead` from `TaskValidatorTest`.
   Run `mvn clean verify`. *Acceptance criteria:* you have recorded whether the gate still passes, which lines or branches turned red in the report, and an answer to this question: "is 80% enough to trust this validator?"

4. **SonarQube locally.**
   ```bash
   docker compose -f docker-compose.sonar.yml up -d sonarqube   # wait until http://localhost:9000 shows the login page
   # log in as admin/admin, change the password, create a token under My Account > Security
   export SONAR_TOKEN=<token>
   mvn -B verify
   docker compose -f docker-compose.sonar.yml run --rm scanner
   # or, without the scanner container: mvn -B sonar:sonar -Dsonar.token=$SONAR_TOKEN
   ```
   *Acceptance criteria:* the project appears in SonarQube with coverage above 80%, and the Quality Gate shows "Passed". You have written down one issue Sonar reports, if any, and whether you agree with it. Clean up with `docker compose -f docker-compose.sonar.yml down -v`.

5. **Raise the bar.** Change `jacoco.minimum.branch` to `0.95` in `pom.xml`.
   *Acceptance criteria:* you have seen whether the build fails. If it does, write the test that brings it back above the bar rather than lowering the number. Then put the threshold back to `0.70`, and explain why the team, not one developer, should own this number.

6. **Configuration without rebuilding.** Using only an environment variable, make the validator accept 200-character titles.
   *Acceptance criteria:* a new test in `AppConfigTest` or `TaskValidatorTest` that uses `AppConfig.load(Map.of("TASKS_MAX_TITLE_LENGTH", "200"))` passes, and no production code changed. In two sentences, explain how this relates to best practice #12.

7. **Map Jenkins to Actions.** Without looking at the table above, annotate each stage of the `Jenkinsfile` with its GitHub Actions equivalent.
   *Acceptance criteria:* every Jenkins stage and `post` block is mapped. You have also named one thing Jenkins does here that the Actions example does differently, such as notifications or the quality-gate wait.

8. **(Optional) Run Jenkins.** Start `jenkins/jenkins:lts-jdk21` in Docker, install the plugins listed at the top of the `Jenkinsfile`, and create a pipeline job that uses it.
   *Acceptance criteria:* a green build that shows test results. Then a red build after you repeat exercise 2 on a branch.

## Use your agent

**Prompt 1: explain my pipeline.**
```text
Role: DevOps mentor.
Context: labs/ch09-ci-quality-gates: pom.xml (JaCoCo), Jenkinsfile, ci-examples/github-actions-ci.yml.
Task: Walk through what happens, in order, when a developer pushes a commit that deletes a test.
  Name the exact plugin goal that fails the build and the line in pom.xml that sets the threshold.
Constraints: Refer to files and line numbers. No generic CI theory.
```

**Prompt 2: write tests to close a coverage gap, then let me review them.**
```text
Context: JaCoCo report at target/site/jacoco/jacoco.xml shows uncovered lines in <Class>.
Task: Write JUnit 5 + AssertJ tests that cover the uncovered BEHAVIOR (not just the lines).
Constraints: Each test name states a business rule. No assertions that merely call a method
  without checking the result. Do not change production code.
Acceptance: `mvn verify` passes; tell me which branches each test covers.
```

**Prompt 3: translate a pipeline.**
```text
Translate this Jenkinsfile into a GitHub Actions workflow with the same triggers, stages,
timeouts, artifacts and failure behavior. Mark anything that has no direct equivalent.
<paste Jenkinsfile>
```

**Prompt 4: config review.**
```text
Review AppConfig and app.properties against "never hard-code deployment infrastructure"
and "no secrets in Git". List violations or risks, and propose how secrets (e.g. a DB password)
should reach the app in Docker, Jenkins and GitHub Actions.
```

## Review the agent's output

- [ ] **No gaming the gate.** The agent did not lower `jacoco.minimum.*`, add JaCoCo `excludes` or delete code to raise the percentage.
- [ ] **Tests assert behavior.** Every new test checks a result, not just "runs without exception". Coverage without assertions is the "false sense of code stability" the book warns about.
- [ ] **No secrets committed.** Tokens come from `SONAR_TOKEN` or CI secrets, never from `sonar-project.properties`, the `Jenkinsfile` or a workflow file.
- [ ] **Pipelines run the same command as developers** (`mvn verify`), so the gate can't pass locally and fail in CI, or the other way around.
- [ ] **Action and plugin versions are pinned** (`@v4`, `0.8.12`), not `latest` in a production pipeline. The local SonarQube image uses `community` for convenience only.
- [ ] I ran `mvn verify` myself after the agent's change and read the `jacoco:check` line.

## Reflection questions

1. Exercise 2 showed a build where every test passes but the build still fails. Why is that the *right* outcome?
2. The book calls 80% "the minimum" and 100% "not cost-effective". Where would you set the gate for a payment service? For a prototype? Who should decide?
3. Coverage measures what the tests *ran*, not what they *checked*. How could you have 90% coverage and still ship the bug from exercise 3?
4. The book describes nightly builds that e-mail a report. Modern teams gate every pull request. What does each approach catch that the other misses?
5. Which is easier to keep in sync with your code, a `Jenkinsfile` or a GitHub Actions workflow? Why does keeping either one in the repository matter for configuration management?
