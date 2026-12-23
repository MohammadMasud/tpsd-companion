# Branching strategies: trunk-based vs GitFlow

Chapter 4 describes a single feature-branch life cycle: branch, commit, push, pull request, merge, delete. Teams wrap that cycle in a **branching strategy**. The two you will meet most often are below.

## Trunk-based development
Everyone integrates into `main` (the trunk) at least daily, through **short-lived** branches that last hours to a couple of days. Unfinished work hides behind **feature flags**. Releases are cut from `main`, either continuously or by tagging.

```mermaid
gitGraph
  commit id: "feat: A"
  branch feat/search
  commit id: "search"
  checkout main
  merge feat/search
  commit id: "fix: B" tag: "v1.4.0"
  branch feat/export
  commit id: "export (flag off)"
  checkout main
  merge feat/export
  commit id: "feat: C" tag: "v1.5.0"
```

## GitFlow
There are long-lived `main` (production) and `develop` (integration) branches, plus `feature/*` from `develop`, `release/*` for stabilization, and `hotfix/*` from `main` that are merged back into both.

```mermaid
gitGraph
  commit id: "v1.0" tag: "v1.0.0"
  branch develop
  commit id: "dev"
  branch feature/search
  commit id: "search 1"
  commit id: "search 2"
  checkout develop
  merge feature/search
  branch release/1.1
  commit id: "bump + fixes"
  checkout main
  merge release/1.1 tag: "v1.1.0"
  checkout develop
  merge release/1.1
  checkout main
  branch hotfix/1.1.1
  commit id: "fix"
  checkout main
  merge hotfix/1.1.1 tag: "v1.1.1"
  checkout develop
  merge hotfix/1.1.1
```

## Comparison
| | Trunk-based | GitFlow |
|---|---|---|
| Long-lived branches | `main` only (plus optional release branches) | `main` and `develop`, plus release and hotfix branches |
| Branch lifetime | hours to about 2 days | days to weeks |
| Merge pain | small and frequent | larger and rarer, so riskier |
| Needs | strong CI, good automated tests, feature flags | discipline to merge in both directions |
| Release cadence | continuous or very frequent | scheduled and versioned |
| Fits | SaaS and web apps, DevOps teams, the capstone | shipped or installed software, several supported versions, regulated release gates |
| Book link | Ch 4: "sync frequently… do not keep the code broken for more than 4 hours"; Ch 17: *Release Management*, "release incrementally" | Ch 17: *Software Quality Assurance*, where a regression phase before release needs a stabilization branch |

## A sensible default for new teams
Start trunk-based. Use short feature branches, pull requests with required CI, squash merges and Conventional Commits. Add a **`release/x.y` branch only when you must support an older version**, as in Lab Exercise 5. Cherry-pick fixes from `main` into it, never the other way round.

## Exercise
For each team below, choose a strategy and justify it in two or three sentences:
1. Four developers shipping the Task Manager web app to production several times a day.
2. A team shipping a desktop app that customers install, with versions 2.x and 3.x both supported.
3. A bank's payments team with a mandatory two-week QA sign-off before every release.

**Acceptance criteria:** each answer names the release cadence, how hotfixes flow, and what CI and test maturity the choice assumes.
