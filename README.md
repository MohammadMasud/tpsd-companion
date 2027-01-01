# TPSD Companion: hands-on projects for *Transitioning into Professional Software Development (AI Edition)*

This repository holds the code that goes with **Transitioning into Professional Software Development, AI Edition** by Mohammad Masud.
The book gives you the map, and this repo is where you practice it.

## About the book

📖 **Get the book on Amazon:** [Kindle edition](https://www.amazon.com/dp/B0GYK377X5). Other formats are on the product page and the [author page](https://www.amazon.com/stores/Mohammad-Masud/author/B07HMTTY23).

*Transitioning into Professional Software Development (AI Edition)* is about the distance between finishing a computer science degree and working as a professional software engineer. The author describes that distance as a river between two cities. The book is the bridge. It doesn't teach syntax. It gives a map of what professional teams actually do, and of where to find current, reliable knowledge on each topic.

This edition opens with the biggest change the field has seen: **agentic development**. GenAI has merged the old roles of developer, business analyst, QA engineer and architect into one broader role, supported by AI agents. So the book's new starting point is the developer as an *orchestrator*. You think in systems, communicate intent through **prompt engineering**, explore quickly with **vibe coding**, and bring discipline with **Spec Driven Development**, which the author calls the modern form of the Model Driven Development he practised with UML two decades ago, this time written in natural language. A full project walkthrough builds and deploys a production-style application with specialized agents for architecture, backend, frontend, QA, DevOps and review. The rule throughout: define clearly, prompt effectively, iterate intelligently, validate rigorously.

The rest of the book covers the foundations an agent can't replace: how teams work and why unit tests should be written alongside the code; programming paradigms, development environments and Git; waterfall, agile, Scrum, XP, TDD and design thinking, with myths separated from truths; a deep dive into Scrum's roles, artifacts and ceremonies; and professional frameworks such as Spring and React. It also covers software quality, including the author's own **risk-weighted, change-oriented and usage-driven testing** strategies and the **Software Confidence Index**; CI/CD, cloud and DevOps; requirement analysis, **requirement triangulation** and estimation models; architecture, design patterns and UML; secure development; databases and big data; a first look at machine learning and quantum computing; and the craft and ethics of the profession.

This repository turns that map into practice. The capstone is built the way Chapter 1 teaches, and each chapter has a lab.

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

## The companion repos for the author's books
All three books are on the [author's Amazon page](https://www.amazon.com/stores/Mohammad-Masud/author/B07HMTTY23).

- [**tpsd-companion**](https://github.com/MohammadMasud/tpsd-companion): hands-on projects for *Transitioning into Professional Software Development (AI Edition)*, for developers starting their careers. [Kindle on Amazon](https://www.amazon.com/dp/B0GYK377X5)
- [**tsdm-companion**](https://github.com/MohammadMasud/tsdm-companion): AI management companions for *Transitioning into a Software Development Manager*, for engineers becoming managers. [Kindle on Amazon](https://www.amazon.com/dp/B0BRMJH4PL)
- [**c2mc-companion**](https://github.com/MohammadMasud/c2mc-companion): AI transformation companions for *Chaos to a Managed Chaos*, for leaders transforming a software organization. [Kindle on Amazon](https://www.amazon.com/dp/B0HYJS5N69)

## License

The code is under the MIT License (see [LICENSE](LICENSE)). The book text is copyright © 2026 Mohammad Masud and is not included.
=======
# TPSD
