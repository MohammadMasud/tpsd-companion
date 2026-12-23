# Lab 06: Scrum kit (`scrumkit` + templates)

Everything a Task Manager team needs to run Scrum the way the book describes: ready-to-copy templates
for the artifacts and events, a product backlog for the capstone, GitHub issue forms, a guide to set up a
GitHub Projects board, and a small tool for burn-down, velocity, sprint planning and task checks.

```text
ch06-scrum-kit/
├── templates/
│   ├── user-story.md              story + acceptance criteria + INVEST check (with a capstone example)
│   ├── task.md                    task template with the 4 h / 8 h size rule
│   ├── definition-of-ready.md     DoR
│   ├── definition-of-done.md      DoD
│   ├── sprint-planning-agenda.md  4-hour agenda that ends with a full task board
│   ├── daily-scrum.md             the three questions, plus board checks
│   ├── sprint-review.md           demo agenda and feedback log
│   ├── retrospective.md           worked well / did not / do differently, top-3 vote
│   ├── product-backlog.csv        16 ranked items for the capstone, with points and DoR status
│   └── github/ISSUE_TEMPLATE/     user story, task and impediment issue forms (copy into .github/)
├── github-project-setup.md        create a GitHub Projects board with the gh CLI
├── src/scrumkit/                  burndown, velocity, plan, tasks
├── examples/                      sprint 6 burn-down, velocity history, sprint 6 tasks
└── tests/
```

## Book chapters and sections

**Chapter 5, Methodologies:** "How to reap the best out of Agile" (release planning with affinity sizing,
"Do the right Sprint planning", "Use visuals everywhere and anywhere", "Track and remove impediments"),
"Scrum".

**Chapter 6, Scrum:** "How (and why) to build a Scrum team", "Scrum Team Roles", "Scrum Artifacts" (User
Story, Task, Product Backlog, Sprint Backlog, DoR, DoD, Burn-down chart, Sprint Velocity), "Scrum
Cadence" (Sprint, Product Backlog Grooming, Sprint Planning, Daily Scrum, Review, Retrospective) and
"Scrum pre-requisites".

## Learning goals

1. Write user stories that say **what**, not **how**, and pass INVEST, with testable acceptance criteria.
2. Use the DoR and DoD as the two lightweight contracts that keep disputes out of the sprint.
3. Break stories into tasks the way the book asks: by the whole team, at most 8 hours each, with new
   tasks during the sprint kept under 20%.
4. Read a burn-down chart and spot the patterns the book warns about: flat lines from unclosed stories,
   and scope added mid-sprint.
5. Use velocity as empirical data to forecast capacity and plan a sprint from a ranked backlog.
6. Check product backlog health with the book's litmus test: 2-3 sprints of ready stories.

## How to run

Python 3.10 or later. From this folder:

```bash
python -m venv .venv && source .venv/bin/activate
pip install -e '.[dev]'           # add ,chart for PNG charts: '.[dev,chart]'
pytest -q
```

Or with Docker: `docker run --rm -v "$PWD":/w -w /w python:3.11-slim sh -c "pip install -q -e '.[dev]' && pytest -q"`

```bash
python -m scrumkit burndown examples/burndown_sprint6.csv --days 10
python -m scrumkit burndown examples/burndown_sprint6.csv --days 10 --png burndown.png   # needs matplotlib
python -m scrumkit velocity examples/velocity_history.csv --remaining 67
python -m scrumkit velocity examples/velocity_history.csv --png velocity.png
python -m scrumkit plan templates/product-backlog.csv --velocity examples/velocity_history.csv
python -m scrumkit plan templates/product-backlog.csv --capacity 22 --fill
python -m scrumkit plan templates/product-backlog.csv --velocity examples/velocity_history.csv --focus 0.8
python -m scrumkit tasks examples/tasks_sprint6.csv
python -m scrumkit tasks examples/tasks_sprint6.csv --strict     # exit code 2 if a task needs splitting
```

What each command does:

| Command | Input | Output |
|---|---|---|
| `burndown` | `day,remaining` (day 0 = committed points) | ASCII chart with actual (`#`) and ideal (`.`) lines, gap to ideal, projected finish day, warnings for scope increases and 2+ days without burn; optional PNG |
| `velocity` | `sprint,committed,completed` | rolling average (default 3 sprints), say/do ratio, forecast capacity with range, stability from the coefficient of variation (≤10% stable, ≤20% fairly stable), sprints left for a backlog |
| `plan` | backlog CSV plus `--capacity` or `--velocity` | stories pulled in rank order until capacity is used. It stops at the first ready story that does not fit (strict) or skips it with `--fill`; skips stories that fail the DoR; flags stories over 8 points for splitting; checks backlog health |
| `tasks` | `story,task,hours,owner,added_during_sprint` | tasks by size band (≤4 h desirable, 4-8 h OK, >8 h split), hours per story, share of tasks added during the sprint against the 20% threshold |

Sample burn-down for sprint 6 (10 days, 21 points):

```text
Day 8: 8 points left, ideal 4.2 -> 3.8 points behind the ideal line.
At the current rate (1.6 points/day) the work finishes on day 12.9, AFTER the sprint ends: course-correct now.
! Day 6: remaining went UP by 2 points. Was the added work agreed with the Developers?
! Days 2-4: no points burned. Stories not closed when their tasks finish, or a blocker?
```

Thresholds the tools take from the book: tasks of 4 h or less are desirable, 4-8 h OK, over 8 h split;
new tasks during the sprint at most 20%; a healthy backlog holds 2-3 sprints of ready stories; sprints
of 2-4 weeks. Thresholds that are **this lab's choice**: stability bands for the coefficient of
variation, a 3-sprint rolling window, and "over 8 points" as the split flag.

## Exercises

1. **Rewrite a story.** Pick `US-10` from the backlog and write it in full with `templates/user-story.md`,
   including the INVEST table. *Acceptance:* at least three Given/When/Then criteria, one of them an
   error case, and no technology named in the story text.
2. **Split the epic.** `EP-1 Deploy to AWS with Terraform` (13 points) fails the DoR. Split it into
   stories of 5 points or less and add them to the backlog CSV. *Acceptance:* `scrumkit plan` no longer
   lists EP-1 under "Consider splitting", the priorities stay unique, and `pytest` still passes
   (update the test's expected values deliberately and explain the change in your commit message).
3. **Ideal line with weekends.** The burn-down's ideal line assumes every sprint day is a working day.
   Add an optional `--working-days` file (one ISO date per line) so the ideal line stays flat on
   non-working days. *Acceptance:* a new test with a weekend in the middle, and unchanged output when the
   option is not given.
4. **Story-level burn-up.** Add a `burnup` command that plots completed points and total scope as two
   lines, so scope changes are visible instead of hidden in a burn-down. *Acceptance:* uses the same CSV
   plus an optional `scope` column; tests cover a scope increase.
5. **Run a sprint on paper.** With two or three classmates, plan sprint 1 from the backlog: run
   `plan`, write tasks for each selected story in a CSV, and run `tasks`. *Acceptance:* no task over 8
   hours, and the tasks' total hours fit your team's real available hours.
6. **Board in GitHub.** Follow `github-project-setup.md` in your fork of the capstone. *Acceptance:* a
   screenshot of the board grouped by Status and a backlog view sorted by Priority.
7. **Retrospective experiment.** Run `templates/retrospective.md` after a real or simulated sprint.
   *Acceptance:* three experiments, each with an owner and a measurable "how we will know".

## Use your agent

1. *"Act as a Product Owner coach. Read `templates/product-backlog.csv` and the capstone spec in
   `../../capstone/specs/01-product-spec.md`. For each story, write acceptance criteria in Given/When/Then
   form and flag any story that fails INVEST, saying which letter it fails and why."*
2. *"Implement Exercise 3 (`--working-days` for burndown) test-first in `src/scrumkit/core.py`. Keep the
   default behaviour identical, run `pytest -q`, and show me the output and a sample ASCII chart."*
3. *"Break story US-11 into tasks for a team of three (backend, frontend, QA skills). Every task must be
   8 hours or less. Output a CSV in the format of `examples/tasks_sprint6.csv`, then run `python -m
   scrumkit tasks` on it and show the result."*
4. *"Read `github-project-setup.md`. Without running anything, review each `gh` command for mistakes
   against the current `gh project --help` output and list what you would change."*

## Review the agent's output

- [ ] Do the user stories describe **what** the user wants, without naming frameworks, tables or endpoints?
- [ ] Is every acceptance criterion testable by someone who did not write it?
- [ ] Are the tasks really at most 8 hours, and do they cover testing and review, not just coding?
- [ ] Did the agent *assign* tasks to people? The book says Developers pull tasks; that is a red flag.
- [ ] For code changes: tests first, default behaviour unchanged, `pytest -q` output shown.
- [ ] For `gh` commands: nothing destructive, nothing run without your say-so, scopes explained.

## Reflection questions

1. The book calls the DoR and DoD the only two "contracts" in a framework that prefers collaboration over contracts. Why are these two worth the exception?
2. Your burn-down was flat for three days and then dropped sharply. Which two causes does the book point to, and how would you tell them apart?
3. Why does the book insist that the whole team creates tasks, and that each Developer pulls them? What happens to self-organisation when a manager assigns them?
4. Velocity went 18, 22, 20, 17, 23. Would you commit to 23 next sprint? What would you say to a manager who wants velocity to "go up"?
5. Which Scrum prerequisite from the end of Chapter 6 (CI/CD, organisational culture, respect) is weakest where you work or study, and what is one step to improve it?
