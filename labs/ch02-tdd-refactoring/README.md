# Lab 02: Test-first development and refactoring

> **Book:** Chapter 2, *Foundation to Professional Software Development*: "Why the development of Unit Tests should go in parallel" and "Refactoring Essentials". Chapter 5, *Software Development Methodologies*: "Pair Programming" and "Test-Driven Development".

This lab has two parts. Do them in order.

| Part | Folder | What you practice | Time |
|---|---|---|---|
| A | [`tdd-kata/`](tdd-kata/) | Red, green, refactor on the Task Manager's due-date and priority rules, with your AI agent as the navigator | 60–90 min |
| B | [`refactoring/`](refactoring/) | Pinning legacy behavior with characterization tests, then removing code smells without changing what the code does | 60–90 min |

Each part has a `start/` folder (where you work) and a `solution/` folder (one possible answer). Every folder is its own Maven project with its own `pom.xml`, so you can open and run each one on its own.

## The author's position, in brief

Chapter 2 argues for **"Unit Testing in Parallel"** rather than **"After the fact Unit Testing"**. When you write tests along with the code, you reuse the validation logic you already have in your head. When you write them later, you have to rebuild it. The chapter sets **80% coverage as the minimum** for a production codebase. It also notes that with GenAI you no longer handcraft every test: you have the agent generate tests and then *you review them for completeness*.

The same chapter calls full TDD "too extreme and relatively rare". Chapter 5 then describes TDD as part of Extreme Programming that is "getting momentum once again". Part A lets you try strict TDD on a small, safe problem, so you can form your own opinion. Part B is the everyday case: code that already exists and has no tests.

## What runs in CI, and why the `start/` tests fail

The TDD `start/` project is **red on purpose**. Its tests were written before the code, and the code is still stubs. So:

| Folder | `mvn verify` result | Run by CI? |
|---|---|---|
| `tdd-kata/start` | **Fails** (33 of 34 tests red). This is the starting point of the kata. | Compile check only: CI runs `mvn -B verify -DexcludedGroups=kata`, which compiles the main and test code and skips the tagged tests. |
| `tdd-kata/solution` | Passes (34 tests) | Yes |
| `refactoring/start` | Passes (22 characterization tests) | Yes |
| `refactoring/solution` | Passes (22 characterization tests and 1 golden master test) | Yes |

**How the red tests are marked:** every test class in `tdd-kata/start` carries the JUnit 5 tag `@Tag("kata")`. Surefire's `excludedGroups` property filters on that tag, so `-DexcludedGroups=kata` builds the project without running them. The workflow in [`.github/workflows/labs-java.yml`](../../.github/workflows/labs-java.yml) runs `verify` on the three green projects. For the kata `start`, it only checks that the code compiles, so a broken stub can't slip in unnoticed.

When you work in `start/`, do **not** pass `-DexcludedGroups`. You want to see the red tests.

## Quick start

```bash
cd labs/ch02-tdd-refactoring/tdd-kata/start
mvn test                      # red: this is expected

# No Java 21 locally? Use Docker:
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B test
```

Then read [`tdd-kata/README.md`](tdd-kata/README.md).
