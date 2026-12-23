# Lab 17–18: The craft and the ethics of software development

## Book chapters and sections
- **Chapter 17: The art of software development** (pp. 217–228): *Team Building*, *Project initiation*, *User Experience*, *Requirement Gathering*, *Architecture and Design*, *Development and testing*, *Software Quality Assurance*, *Build and Deployment*, *Release Management*, *Operational Excellence*, *Debugging*.
- **Chapter 18: Ethical Software Development** (pp. 229–240): *The myth of job security*, *Requirement*, *Architecture and design*, *Conway's Law*, *Coding*, *Documentation*.

Chapter 17 argues that software development is as much **art** as engineering and science, because human psychology and creativity shape the outcome. Chapter 18 covers the gray areas that company policies don't reach. Each area gets an **individual** remedy and a **structural** one, and **transparency** is "the mother of all remedies". This lab turns both chapters into artifacts you'll reuse in your first job, and into scenarios you can rehearse before you meet them for real.

## Learning goals
- Produce the operational paperwork of a professional team: initiation one-pager, release plan, release notes, runbook, on-call handoff, blameless postmortem and debugging journal
- Debug systematically using the book's five "arts of debugging", with written evidence
- Predict architecture from team structure (**Conway's Law**), and redesign teams to get the architecture you want
- Reason through ethical dilemmas with stakeholders, options, and individual and structural remedies
- Apply an **AI ethics checklist** to agentic development: attribution, licensing, privacy in prompts, and human review before merging

## Prerequisites
- Nothing to install. These are Markdown templates and exercises. A Mermaid-capable viewer (GitHub renders Mermaid) helps for the diagrams
- Best done after Labs 4 (Git) and 12 (security), which the templates reference

## How to run
Copy a template into your project and fill it in, for example:
```bash
cp labs/ch17-18-craft-ethics/templates/postmortem.md docs/postmortems/PM-001-overdue-badge.md
```

| Template | Book section | Use it when |
|---|---|---|
| [`templates/project-initiation.md`](templates/project-initiation.md) | Project initiation, Team Building | starting a project or a big feature: bottom-up estimate, vision, ownership |
| [`templates/release-plan.md`](templates/release-plan.md) | Release Management, SQA, Build and Deployment | planning an incremental release with quality gates and rollback |
| [`templates/release-notes.md`](templates/release-notes.md) | Release Management, Requirement Gathering (traceability) | shipping: users first, requirement IDs kept |
| [`templates/runbook.md`](templates/runbook.md) | Operational Excellence | before go-live. Every alert links here |
| [`templates/oncall-handoff.md`](templates/oncall-handoff.md) | Operational Excellence, Team Building (ownership) | weekly on-call rotation |
| [`templates/postmortem.md`](templates/postmortem.md) | Debugging, Ch 12 Controlling, Ch 18 transparency | after any incident, blameless |
| [`templates/debugging-journal.md`](templates/debugging-journal.md) | Debugging (the five arts) | any bug that takes more than 30 minutes |

| Exercise | Book section |
|---|---|
| [`exercises/conways-law.md`](exercises/conways-law.md) | Conway's Law, Architecture and design |
| [`exercises/ethics-cases.md`](exercises/ethics-cases.md) | Requirement, Coding, Documentation, The myth of job security, Architecture and design |
| [`exercises/ai-ethics-checklist.md`](exercises/ai-ethics-checklist.md) | Coding (peer review, scanning) and transparency, applied to AI agents |

## Exercises

### 1. Initiate the capstone
Fill in `project-initiation.md` for the capstone Task Manager (or for the refresh-token feature from spec §9).
**Acceptance criteria:** at least 10 estimate lines, none bigger than 2 days, rolled up with a stated contingency. Every area in the RACI has exactly one accountable person. The problem statement names no technology.

### 2. Debug with a journal
Do Lab 4's Exercise 7 (`git bisect`) or one of the capstone's `debug-labs/` while keeping `debugging-journal.md` open.
**Acceptance criteria:** at least three hypotheses logged, each with an experiment and a result *recorded before you knew the answer*. The "what changed?" table is filled in. The regression test is named.

### 3. Release v1.1 on paper, then for real
Write a `release-plan.md` and `release-notes.md` for a capstone release containing the overdue badge (FR-7) and the "due today" fix.
**Acceptance criteria:** the quality gates link to real CI evidence (or the Lab 12 and 13 outputs). Rollback has a numeric trigger. The release notes have a user-facing section and a developer section, with requirement IDs.

### 4. Game day: runbook, handoff, postmortem
In pairs, one person breaks something in the running capstone (`docker compose up`): stop the database, fill the disk, or deploy a bug. The other responds **using only the runbook**. Then swap roles.
**Acceptance criteria:** the runbook is updated with at least one gap you found, an on-call handoff is written, and a blameless postmortem has a timeline, 5 whys and at least three action items with owners. The root-cause section names no person.

### 5. Conway's Law
Complete Parts A–C of `exercises/conways-law.md`.
**Acceptance criteria:** as listed in the file.

### 6. Ethics cases
Work through the four cases (and the bonus) in `exercises/ethics-cases.md`, alone and then in a group.
**Acceptance criteria:** for each case, the five questions are answered, including the exact first sentence you'd say and what you'd write down (transparency).

### 7. Your AI working agreement
Turn `exercises/ai-ethics-checklist.md` into a one-page agreement for the capstone, and add its PR-template snippet to your fork.
**Acceptance criteria:** as listed in the file, plus one PR in your fork that uses the template honestly.

## Use your agent
1. *"Here is a timeline of an incident (paste it). Draft a blameless postmortem using `templates/postmortem.md`. Use neutral language, no individual blame, 5 whys that end in a system or process cause, and action items labeled prevent, detect or mitigate."*
2. *"Review this runbook section as a new on-call engineer seeing it at 3 a.m. List each step that is ambiguous, assumes knowledge, or lacks a command or link."*
3. *"Generate a draft of release notes from these Conventional Commits (paste `git log v1.0.0..HEAD --oneline`). Group them by user impact, keep the requirement IDs, and flag any commit whose type looks wrong."*
4. *"Act as a skeptical architecture reviewer. Given this team structure and this proposed architecture, apply Conway's Law and list the risks."*
5. *"I'm being asked to implement this requirement: (paste the dark-pattern story from Case 1). Help me write a respectful, evidence-based reply to the product owner that proposes ethical alternatives addressing the same business goal."*

## Review the agent's output
- [ ] Postmortems: did it slip into blame ("the developer failed to…")? Rewrite it as a system cause ("the pipeline allowed…").
- [ ] Release notes: does every claim match the actual diff? Agents can describe changes that weren't made.
- [ ] Runbooks: are the commands correct for **your** environment, and safe (no `DROP`, no `--force`, without a clear warning)?
- [ ] Ethics replies: is it respectful and specific, and does it offer alternatives, or is it preachy or vague? Would you actually send it?
- [ ] Did you paste anything confidential (customer data, internal incident details, secrets) into a tool that isn't approved for it? See the AI ethics checklist, section 3.
- [ ] Is the final text **yours**? You are accountable for what you send and sign.

## Reflection questions
1. Chapter 17 says debugging "can only be learned and can't be taught". After keeping a journal, do you agree? What did writing things down change?
2. The book says one great developer is worth ten mediocre ones, and that motivated people are "infectious". How does that square with a blameless culture? Where is the line between accountability and blame?
3. Chapter 18 calls job security through control a myth. What will **you** do in your first year to build real career security?
4. Which of the four ethics cases do you think you're most likely to face in your first two years? What will you do the first time it happens?
5. AI agents make code cheap and review expensive. Which of Chapter 18's structural remedies (independent review, transparency, documentation in the DoD) become **more** important as a result, and why?
