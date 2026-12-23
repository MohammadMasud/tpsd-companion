# Conventional Commits: a field guide

[Conventional Commits](https://www.conventionalcommits.org/) is a small convention for commit messages. It makes history readable for people, and parseable for tools that generate changelogs and decide version numbers (semantic versioning).

## Format
```
<type>[optional scope][!]: <description>

[optional body: what and WHY, wrapped at ~72 chars]

[optional footer(s): BREAKING CHANGE: ..., Refs: #42, Co-Authored-By: ...]
```

## Types used in this repo
| Type | Use it for | SemVer effect |
|---|---|---|
| `feat` | a new user-visible capability | minor |
| `fix` | a bug fix | patch |
| `docs` | documentation only | none |
| `test` | adding or fixing tests only | none |
| `refactor` | a code change that changes **no behavior** | none |
| `perf` | a performance improvement | patch |
| `style` | formatting or whitespace, with no code meaning | none |
| `build` | build system or dependencies (Maven, npm, Docker) | none |
| `ci` | CI configuration (GitHub Actions, Jenkins) | none |
| `chore` | anything else that isn't src or test | none |
| `revert` | reverts a previous commit | depends |

A `!` after the type or scope, or a `BREAKING CHANGE:` footer, means a **major** version bump.

## Good and bad examples from the Task Manager
| ❌ Avoid | ✅ Prefer |
|---|---|
| `update` | `feat(tasks): filter task list by status (FR-4)` |
| `fixed bug` | `fix(auth): return 401 instead of 500 for unknown username` |
| `wip` | *(squash it away before review; see Lab Exercise 4)* |
| `refactor overdue` *(and it changed behavior!)* | `fix: treat tasks due today as not overdue` |
| `changes from review` | `refactor(tasks): extract TaskMapper from TaskController` |
| `API change` | `feat(api)!: rename dueDate to dueOn`, plus a `BREAKING CHANGE: clients must send dueOn` footer |

In this lab, the planted bug arrives in a commit titled `refactor: ...` that **does** change behavior. A wrong type is a small lie. It misleads reviewers, and it leads changelog tools to skip the change.

## Rules of thumb
1. Write the description in the imperative mood ("add", not "added"). It completes the sentence "If applied, this commit will ...".
2. Keep the subject line to 72 characters or fewer, with no trailing period.
3. Use the body to explain **why**. The diff already shows *what*.
4. Make one logical change per commit, and make sure it builds and passes its tests. That is what makes `git bisect` work.
5. Reference requirement and issue IDs (`FR-3`, `#42`). Chapter 17's *Requirement Gathering* section asks for traceability through the whole life cycle.
6. AI-assisted commits should follow your team's attribution policy, for example a `Co-Authored-By:` footer. See the ethics checklist in Lab 17–18.

## Enforce it (optional)
- [commitlint](https://commitlint.js.org/) with a `commit-msg` hook (Husky or `pre-commit`)
- PR title linting (for example `amannn/action-semantic-pull-request`) when you squash-merge
- [release-please](https://github.com/googleapis/release-please) or semantic-release to generate `CHANGELOG.md` and tags
