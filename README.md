# TPSD Companion: hands-on projects for *Transitioning into Professional Software Development (AI Edition)*

This repository holds the code that goes with **Transitioning into Professional Software Development, AI Edition** by Mohammad Masud.
The book gives you the map, and this repo is where you practice it.

## What's inside

| Folder | What it is | Book chapters |
|---|---|---|
| [`capstone/`](capstone/) | **Task Manager**: a production-style full-stack app (Spring Boot, React with TypeScript, PostgreSQL, Docker, GitHub Actions, AWS Terraform), built with Spec Driven Development and a team of AI agents | 1, 2, 7, 8, 9, 11, 12, 17 |
| [`labs/ch02-tdd-refactoring/`](labs/ch02-tdd-refactoring/) | Test-first kata and a smelly codebase to refactor | 2, 5 |
| [`labs/ch03-paradigms/`](labs/ch03-paradigms/) | One problem solved in OOP, functional and procedural style | 3 |
| [`labs/ch04-git-workflow/`](labs/ch04-git-workflow/) | Exercises on branching, pull requests and merge conflicts | 4 |
| [`labs/ch06-scrum-kit/`](labs/ch06-scrum-kit/) | User story, Definition of Ready and Definition of Done templates, plus a burndown and velocity tool | 5, 6 |
| [`labs/ch08-quality-strategies/`](labs/ch08-quality-strategies/) | Risk-weighted, change-oriented and usage-driven testing tools, plus the Software Confidence Index (SCI) | 8 |
| [`labs/ch09-ci-quality-gates/`](labs/ch09-ci-quality-gates/) | JaCoCo and SonarQube quality gates, with a Jenkinsfile and GitHub Actions side by side | 9 |
| [`labs/ch10-estimation/`](labs/ch10-estimation/) | Calculators for COCOMO, Function Points, Use Case Points, story points and the cone of uncertainty, plus requirement triangulation | 10 |
| [`labs/ch11-design-patterns-uml/`](labs/ch11-design-patterns-uml/) | Labs for the Gang of Four (GoF) patterns, with PlantUML diagrams | 11 |
| [`labs/ch12-secure-sdlc/`](labs/ch12-secure-sdlc/) | Threat model, secure-SDLC checklists and a vulnerable-code fix lab | 12 |
| [`labs/ch13-databases/`](labs/ch13-databases/) | Normalization, partitioning and indexing in Postgres, and CAP/BASE in MongoDB | 13 |
| [`labs/ch14-big-data/`](labs/ch14-big-data/) | Local PySpark exercises, including MapReduce | 14 |
| [`labs/ch15-ml-intro/`](labs/ch15-ml-intro/) | A first ML model that predicts overdue tasks | 15 |
| [`labs/ch16-quantum/`](labs/ch16-quantum/) | Superposition and entanglement with Qiskit | 16 |
| [`labs/ch17-18-craft-ethics/`](labs/ch17-18-craft-ethics/) | Templates for releases, runbooks and postmortems, plus Conway's Law and ethics exercises | 17, 18 |

## How to use this repo

1. **Read the chapter first.** Every lab README says which chapter and section it supports.
2. **Work in `start/`, and compare with `solution/`** where a lab has both.
3. **Use your agent.** Each lab lists prompts you can paste into Claude Code, Codex, Copilot or Cursor. As the book says: *define clearly, prompt effectively, iterate intelligently, validate rigorously.*
4. **Never trust output you haven't run and reviewed.**

## Prerequisites

- Git, plus Docker with Docker Compose. Most labs can run entirely in containers.
- Java 21 and Maven 3.9 for the Java labs and the capstone backend. You can also run them through Docker.
- Node.js 20 or later for the capstone frontend.
- Python 3.10 or later for the tool and data labs.
- Optional: a devcontainer or GitHub Codespaces (see `.devcontainer/`).

## License

The code is under the MIT License (see [LICENSE](LICENSE)). The book text is copyright © 2026 Mohammad Masud and is not included.
=======
# TPSD
