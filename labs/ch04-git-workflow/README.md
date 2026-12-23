# Lab 4: Professional Git workflow

## Book chapter and sections
**Chapter 4: Software Development Environment**, sections *Source Code Management* and *Git* (pp. 53–56).

The book makes three points that this lab turns into practice:

1. If you don't use source control, you aren't doing professional software development. Keep code on a server, keep its versions, and take point-in-time snapshots to build and deploy (tags and releases).
2. Daily habits matter. Sync at the start of the day, push at the end, sync often in between, and don't leave the code broken for more than about four hours. If merging scares you, you aren't syncing often enough.
3. The basic life cycle is clone, branch, commit, push, pull request, review and merge, delete the branch, and pull.

This lab takes the life cycle further, into the situations that cause trouble in a first job: conflicts, a messy history, hotfixes and "which commit broke it?".

## Learning goals
By the end you can:
- sync safely at the start of a day (`fetch`, `pull --ff-only`, `pull --rebase`)
- resolve a merge conflict on purpose, not by panic
- explain when to **rebase** and when to **merge**, and clean up a branch with interactive rebase before review
- **cherry-pick** a fix onto a release branch, and **tag** a release
- find the commit that introduced a bug with **`git bisect run`**
- run a GitHub **pull request** flow from the terminal with `gh`
- write **Conventional Commits** and choose between **trunk-based** development and **GitFlow**

## Prerequisites
- Git 2.23 or later (for `git switch`; run `git --version`)
- Python 3 (the practice project is a tiny Python module, and its tests use `unittest`)
- For Exercise 8 only: a GitHub account and the [GitHub CLI](https://cli.github.com/) (`gh auth login`)

## How to run
```bash
cd labs/ch04-git-workflow
./setup.sh                   # creates ./git-practice  (use --force to rebuild it)
cd git-practice/task-manager
git log --oneline --graph --all --decorate
```

`setup.sh` builds everything locally. It never touches your global Git config or any real remote:

| Path | Plays the role of |
|---|---|
| `git-practice/remote.git` | GitHub, the shared "origin" (a bare repo) |
| `git-practice/task-manager` | **your** clone, where you do every exercise |
| `git-practice/teammate` | Alice's clone. She pushed a commit while you were away |
| `git-practice/check_overdue.py` | a script that reproduces bug report #42, used for bisect |

The project is a 60-line Python version of the capstone Task Manager (`capstone/specs/01-product-spec.md`): `create_task`, status transitions (TODO, IN_PROGRESS, DONE), `is_overdue`, `summary` and `format_task`.

What the history contains (you will discover these in the exercises):
- `main`: 13 commits in Conventional Commits style by Alice, Bob and you, with tag `v0.1.0`
- `origin/release/0.1`: cut from `v0.1.0`. It receives hotfixes only
- `origin/feature/due-date-in-format`: Bob's branch. It **will conflict** with `main`
- `feature/search`: your local, unpushed branch with messy commits (`wip`, `more stuff`, `fix typo`, `tests`)
- a bug planted somewhere after `v0.1.0`
- one commit on the remote that you don't have yet

To check that the lab itself works: `tests/test_setup.sh` (26 checks).

## Exercises

### 1. Start-of-day sync
The book says to sync before you start work. Find out what changed overnight without changing your branch, then bring it in.
```bash
git fetch origin
git log --oneline main..origin/main      # what is new upstream?
git pull --ff-only origin main           # refuse anything except a fast-forward
```
**Acceptance criteria:** `git status -sb` shows `## main...origin/main` with no "behind". You can say who pushed the new commit and what it changed (`git show origin/main`).

### 2. A feature branch and a guaranteed merge conflict
Review Bob's branch, then merge it into a local branch.
```bash
git switch -c integrate-due-date main
git log --oneline main...origin/feature/due-date-in-format   # commits on each side
git merge origin/feature/due-date-in-format                   # CONFLICT (content) in tasks.py
```
`main` changed `format_task` to show the status first, and Bob changed the same line to add the due date. Neither side is "right", because the product wants both.

1. Run `git status` and `git diff` to see the conflict. Read both sides between `<<<<<<<`, `=======` and `>>>>>>>`.
2. Edit `tasks.py` so `format_task` shows the status first **and** the due date, for example `[TODO] Pay rent (due 2026-02-01)`.
3. `python3 -m unittest -v`, then `git add tasks.py`, then `git commit`.

**Acceptance criteria:** no conflict markers are left (`grep -n '<<<<<<<' tasks.py` prints nothing). The tests pass. `git log --graph --oneline` shows a merge commit with two parents. You can explain why the conflict happened (both sides changed the same lines since the merge base: `git merge-base main origin/feature/due-date-in-format`).

> Tip: `git merge --abort` gets you back to safety at any time. Try `git config merge.conflictstyle diff3` (or `zdiff3` on Git 2.35 and later) to also see the original line.

### 3. Rebase vs merge
Your `feature/search` branch is behind `main`. Bring it up to date in two ways and compare.
```bash
git switch feature/search
git branch search-merge && git branch search-rebase

git switch search-merge  && git merge main          # creates a merge commit
git switch search-rebase && git rebase main         # replays your 4 commits on top of main
git log --oneline --graph search-merge  -8
git log --oneline --graph search-rebase -8
```
**Acceptance criteria:** you can show that `search-rebase` has a linear history and **new commit hashes**, while `search-merge` keeps the original commits plus a merge commit. In two sentences in your notes, state the golden rule: *rebase only commits that nobody else has*, meaning branches you haven't pushed or shared. Then explain why.

| | Merge | Rebase |
|---|---|---|
| History | true, but can be noisy | linear and easy to read |
| Rewrites commits? | no | yes (new hashes) |
| Safe on shared branches? | yes | no, only on your own unpushed branch |
| Conflicts | resolved once | may be resolved per replayed commit |

### 4. Clean up with interactive rebase (you do this one by hand)
Reviewers shouldn't have to read `wip`, `more stuff` and `fix typo`. Squash your four commits into one or two meaningful Conventional Commits **before** opening a pull request.
```bash
git switch feature/search
git rebase -i main
```
In the editor that opens, change the plan to something like:
```
pick   <sha1> wip
fixup  <sha2> more stuff
fixup  <sha3> fix typo
squash <sha4> tests
```
(Your editor shows the real short hashes.)
Save, then write the final message, for example:
```
feat(search): add keyword search over task title and description

Case-insensitive search used by the task list filter box.
Includes unit tests.
```
**Acceptance criteria:** `git log --oneline main..feature/search` shows one (or two) well-named commits. `python3 -m unittest` passes. You know how to undo a bad rebase with `git reflog` and `git reset --hard <entry>`.

> No editor setup? `GIT_SEQUENCE_EDITOR="sed -i.bak -e '2,4s/^pick/fixup/'" git rebase -i main` does the same without an editor. `git reset --soft main && git commit` is the blunt alternative.

### 5. Cherry-pick a hotfix onto the release branch
Customers on `v0.1.0` can create tasks with a blank title, which breaks spec FR-3. The fix is already on `main`, so ship it as `v0.1.1` **without** shipping the unreleased features (or the bug) on `main`.
```bash
git log --oneline --grep '^fix' main                 # find the fix
git switch -c release/0.1 origin/release/0.1
git cherry-pick -x <fix-sha>                         # -x records where it came from
python3 -m unittest -v
python3 -c "import tasks; tasks.create_task('   ')"  # should raise ValueError
```
**Acceptance criteria:** the release branch has exactly one new commit, and its message ends with `(cherry picked from commit ...)`. `summary()` and `sort_by_due_date()` are **not** on the release branch (`grep -c def tasks.py`).

### 6. Tags and releases (the book's "point-in-time snapshot")
```bash
git tag -a v0.1.1 -m "Hotfix: reject blank task titles"
git push origin release/0.1 v0.1.1
git tag -n                                  # list tags with messages
git show v0.1.1 --stat
git describe --tags main                    # e.g. v0.1.0-7-g1a2b3c4
```
**Acceptance criteria:** `git ls-remote --tags origin` lists `v0.1.0` and `v0.1.1`. You can explain the difference between a lightweight tag and an annotated tag, and why releases should use annotated (or signed) tags. On GitHub, `gh release create v0.1.1 --notes-file notes.md` turns a tag into a release page (see the release notes template in `labs/ch17-18-craft-ethics/templates/`).

### 7. Find the bug with `git bisect`
Bug report #42 says "tasks due today show as overdue on the dashboard". It worked in `v0.1.0`. Which commit broke it? The book's first debugging rule (Chapter 17, *Debugging*) is to look for what changed before the software broke. Bisect does this with a binary search.

Manual run (Git checks out a commit, you test it and mark it):
```bash
git switch main
python3 ../check_overdue.py                # BAD on main
git bisect start main v0.1.0               # bad first, then good
python3 ../check_overdue.py                # then: git bisect good  OR  git bisect bad
# ... repeat until Git prints "<sha> is the first bad commit"
git bisect reset
```
Automated run:
```bash
git bisect start main v0.1.0
git bisect run python3 ../check_overdue.py
git bisect reset
```
**Acceptance criteria:** you have identified the first bad commit and its one-character change (`git show <sha>`). You can explain why a commit titled "refactor" that changes behavior is a red flag. Write a regression test in `test_tasks.py` (`test_task_due_today_is_not_overdue`), fix the bug on a `fix/overdue-today` branch, and commit with `fix: ...`.

### 8. The pull-request flow on GitHub with `gh`
Do this against a **throwaway repo in your own account**, not the capstone.
```bash
cd ../task-manager
gh repo create tpsd-git-practice --private --source . --remote github --push
git switch -c fix/overdue-today        # if you didn't create it in Exercise 7
git push -u github fix/overdue-today
gh pr create --base main --title "fix: tasks due today are not overdue" \
  --body "Fixes #42. Adds a regression test. Found with git bisect (see Exercise 7)."
gh pr view --web                       # review it the way a teammate would
gh pr checks                           # if you have CI
gh pr merge --squash --delete-branch
git switch main && git pull github main   # the last step of the book's life cycle
```
**Acceptance criteria:** the PR exists, has a description that links the issue and explains how it was tested, is squash-merged, and its branch is deleted on the remote and locally (`git branch -d`). Then delete the throwaway repo: `gh repo delete tpsd-git-practice`.

### 9. Write it down
Read [`CONVENTIONAL_COMMITS.md`](CONVENTIONAL_COMMITS.md) and [`BRANCHING_STRATEGIES.md`](BRANCHING_STRATEGIES.md). Then write, in `git-practice/NOTES.md`, which branching strategy you would choose for the capstone Task Manager, and why.

**Acceptance criteria:** your choice mentions team size, release frequency, CI maturity and how hotfixes (Exercise 5) would work.

## Use your agent
Paste these into Claude Code, Codex, Copilot or Cursor **from inside `git-practice/task-manager`**:

1. *"Explain the history of this repo: run `git log --oneline --graph --all --decorate` and describe each branch, the tag, and how far each branch has diverged from main. Do not change anything."*
2. *"I'm in the middle of a merge conflict in tasks.py. Show me both sides and the merge base, explain what each side intended, and propose a resolution that keeps both intents. Don't run `git add` or `git commit`. I will review first."*
3. *"Write a `git bisect run` script that reproduces this bug report: 'tasks due today show as overdue'. Exit 0 for good, 1 for bad, 125 when the commit can't be tested."*
4. *"Rewrite the four commits on feature/search into one Conventional Commit. Show me the exact `git rebase -i` plan and the commit message before running anything."*
5. *"Draft a pull-request description for this branch: summary, why, how it was tested, risks, and a checklist."*

## Review the agent's output
- [ ] Did it run any **destructive** command (`reset --hard`, `push --force`, `clean -fd`, `branch -D`, `checkout -- .`) without asking? Agents should propose these, never run them silently.
- [ ] Did it rebase or force-push a **shared** branch (`main`, `release/*`, a teammate's branch)? That breaks other people's clones. Prefer `--force-with-lease` on your own branches only.
- [ ] Did its conflict resolution keep **both** intents, or did it just pick "ours" or "theirs"? Run the tests.
- [ ] Are the commit messages real Conventional Commits that describe *why*, not "update file"?
- [ ] Did it commit anything that shouldn't be in Git (secrets, `.env`, build output, `__pycache__`)?
- [ ] Does the bisect script return the right exit codes, so that a crash isn't treated as "bad"?
- [ ] Does any attribution (for example a `Co-Authored-By:` line) follow your team's policy? See `labs/ch17-18-craft-ethics/exercises/ai-ethics-checklist.md`.

## Reflection questions
1. The book suggests never keeping code broken for more than about four hours. How do short-lived branches and small PRs make that rule easier to keep?
2. Exercise 2's conflict was small because the branches had diverged for only two commits. What would it look like after two weeks? What does that say about "if you feel scared to merge, the need is acute"?
3. When is rewriting history acceptable, and when is it a breach of trust with your team?
4. `git bisect` needs every commit to build and pass its tests. How does that change the way you commit?
5. Your agent can produce a 2,000-line change in a minute. How should PR size limits and review habits change when code is cheap to generate but still expensive to review?
