#!/usr/bin/env bash
# Builds a local Git playground for the Chapter 4 lab.
#
#   ./setup.sh [TARGET_DIR]        (default: ./git-practice)
#   ./setup.sh --force [TARGET_DIR] (delete TARGET_DIR first)
#
# Result:
#   TARGET_DIR/remote.git        a bare repo that plays the role of GitHub ("origin")
#   TARGET_DIR/task-manager/     YOUR working clone (this is where you do the exercises)
#   TARGET_DIR/teammate/         a teammate's clone, used to simulate other people pushing
#   TARGET_DIR/check_overdue.py  a bug-report check script for the `git bisect` exercise
#
# Nothing here touches your global Git config or any real remote.
set -euo pipefail

FORCE=0
if [[ "${1:-}" == "--force" ]]; then FORCE=1; shift; fi
TARGET="${1:-./git-practice}"

if [[ -e "$TARGET" ]]; then
  if [[ $FORCE -eq 1 ]]; then
    rm -rf "$TARGET"
  else
    echo "error: $TARGET already exists. Use --force to recreate it." >&2
    exit 1
  fi
fi

if ! command -v git >/dev/null 2>&1; then
  echo "error: git is not installed" >&2
  exit 1
fi

mkdir -p "$TARGET"
TARGET="$(cd "$TARGET" && pwd)"
REMOTE="$TARGET/remote.git"
WORK="$TARGET/task-manager"
MATE="$TARGET/teammate"

# Deterministic, isolated Git: ignore the reader's global/system config while building.
export GIT_CONFIG_NOSYSTEM=1
export GIT_CONFIG_GLOBAL=/dev/null   # git >= 2.32; harmless on older versions
export GIT_TERMINAL_PROMPT=0

TICK=0
BASE_EPOCH=1767225600   # 2026-01-01T00:00:00Z
commit_as() {           # commit_as "Name" "email" "message"
  TICK=$((TICK + 1))
  local when=$((BASE_EPOCH + TICK * 3600 * 7))
  GIT_AUTHOR_NAME="$1" GIT_AUTHOR_EMAIL="$2" \
  GIT_COMMITTER_NAME="$1" GIT_COMMITTER_EMAIL="$2" \
  GIT_AUTHOR_DATE="@$when +0000" GIT_COMMITTER_DATE="@$when +0000" \
    git commit -q --no-verify -m "$3"
}
ALICE=("Alice Lead" "alice@example.com")
BOB=("Bob Dev" "bob@example.com")
YOU=("You" "you@example.com")

init_repo() {           # init_repo DIR
  git init -q "$1"
  git -C "$1" symbolic-ref HEAD refs/heads/main   # works on old Git without `init -b`
  git -C "$1" config user.name "You"
  git -C "$1" config user.email "you@example.com"
  git -C "$1" config commit.gpgsign false
  git -C "$1" config tag.gpgsign false
  git -C "$1" config core.autocrlf false
  git -C "$1" config pull.rebase false
}

# ---------------------------------------------------------------------------
# 1. Build the shared history in a temporary "seed" repo
# ---------------------------------------------------------------------------
SEED="$TARGET/.seed"
init_repo "$SEED"
cd "$SEED"

cat > README.md <<'EOF'
# Task Manager (Git practice copy)

A tiny Python version of the capstone Task Manager, used only to practise Git.

Run the tests with:

    python3 -m unittest -v
EOF
cat > .gitignore <<'EOF'
__pycache__/
*.pyc
EOF
cat > tasks.py <<'EOF'
"""Task Manager core logic (practice copy)."""
EOF
git add -A; commit_as "${ALICE[@]}" "chore: initial project skeleton"

cat > tasks.py <<'EOF'
"""Task Manager core logic (practice copy)."""

TODO = "TODO"
IN_PROGRESS = "IN_PROGRESS"
DONE = "DONE"
VALID_STATUSES = (TODO, IN_PROGRESS, DONE)


def create_task(title, description="", due_date=None):
    """Return a new task dict. Status always starts as TODO."""
    return {
        "title": title,
        "description": description,
        "status": TODO,
        "due_date": due_date,
    }
EOF
git add -A; commit_as "${ALICE[@]}" "feat: add create_task with default status TODO"

cat > test_tasks.py <<'EOF'
import unittest
from datetime import date

import tasks


class CreateTaskTest(unittest.TestCase):
    def test_new_task_starts_as_todo(self):
        task = tasks.create_task("Write report")
        self.assertEqual(tasks.TODO, task["status"])

    def test_due_date_is_kept(self):
        task = tasks.create_task("Pay rent", due_date=date(2026, 2, 1))
        self.assertEqual(date(2026, 2, 1), task["due_date"])


if __name__ == "__main__":
    unittest.main()
EOF
git add -A; commit_as "${BOB[@]}" "test: cover create_task defaults"

cat >> tasks.py <<'EOF'


ALLOWED_TRANSITIONS = {
    TODO: {IN_PROGRESS, DONE},
    IN_PROGRESS: {TODO, DONE},
    DONE: {IN_PROGRESS},
}


def change_status(task, new_status):
    """Move a task to a new status, refusing invalid transitions."""
    if new_status not in VALID_STATUSES:
        raise ValueError("unknown status: %s" % new_status)
    if new_status not in ALLOWED_TRANSITIONS[task["status"]]:
        raise ValueError("cannot move %s -> %s" % (task["status"], new_status))
    task["status"] = new_status
    return task
EOF
git add -A; commit_as "${ALICE[@]}" "feat: validate status transitions"

cat >> README.md <<'EOF'

## Statuses

`TODO` -> `IN_PROGRESS` -> `DONE`. A `DONE` task can be reopened to `IN_PROGRESS`.
EOF
git add -A; commit_as "${BOB[@]}" "docs: describe task statuses"

cat >> tasks.py <<'EOF'


def is_overdue(task, today):
    """A task is overdue when its due date is before today and it is not DONE."""
    if task["due_date"] is None:
        return False
    return task["status"] != DONE and task["due_date"] < today


def format_task(task):
    return "%s (%s)" % (task["title"], task["status"])
EOF
git add -A; commit_as "${ALICE[@]}" "feat: add is_overdue and format_task helpers"

cat > test_tasks.py <<'EOF'
import unittest
from datetime import date

import tasks


class CreateTaskTest(unittest.TestCase):
    def test_new_task_starts_as_todo(self):
        task = tasks.create_task("Write report")
        self.assertEqual(tasks.TODO, task["status"])

    def test_due_date_is_kept(self):
        task = tasks.create_task("Pay rent", due_date=date(2026, 2, 1))
        self.assertEqual(date(2026, 2, 1), task["due_date"])


class OverdueTest(unittest.TestCase):
    def test_past_due_open_task_is_overdue(self):
        task = tasks.create_task("Old", due_date=date(2026, 1, 1))
        self.assertTrue(tasks.is_overdue(task, today=date(2026, 1, 10)))

    def test_done_task_is_never_overdue(self):
        task = tasks.create_task("Old", due_date=date(2026, 1, 1))
        task["status"] = tasks.DONE
        self.assertFalse(tasks.is_overdue(task, today=date(2026, 1, 10)))


if __name__ == "__main__":
    unittest.main()
EOF
git add -A; commit_as "${BOB[@]}" "test: cover is_overdue for past-due and DONE tasks"
# Annotated tag with a fixed tagger identity and date.
GIT_COMMITTER_NAME="${ALICE[0]}" GIT_COMMITTER_EMAIL="${ALICE[1]}" \
GIT_COMMITTER_DATE="@$((BASE_EPOCH + TICK * 3600 * 7 + 600)) +0000" \
  git tag -a v0.1.0 -m "Release 0.1.0: create tasks, status transitions, overdue check"

# The release branch is cut from v0.1.0 (it receives hotfixes only).
git branch release/0.1 v0.1.0

# --- the planted bug: "due today" now counts as overdue -----------------------
sed 's/task\["due_date"\] < today/task["due_date"] <= today/' tasks.py > tasks.tmp && mv tasks.tmp tasks.py
sed 's/def format_task(task):/def format_task(task):  # used by the CLI and the dashboard/' tasks.py > tasks.tmp && mv tasks.tmp tasks.py
git add -A; commit_as "${BOB[@]}" "refactor: simplify date comparison in is_overdue"

cat >> tasks.py <<'EOF'


def summary(task_list, today):
    """Counts by status plus overdue, like GET /api/tasks/summary."""
    result = {"todo": 0, "inProgress": 0, "done": 0, "overdue": 0}
    keys = {TODO: "todo", IN_PROGRESS: "inProgress", DONE: "done"}
    for task in task_list:
        result[keys[task["status"]]] += 1
        if is_overdue(task, today):
            result["overdue"] += 1
    return result
EOF
git add -A; commit_as "${ALICE[@]}" "feat: add summary counts for the dashboard"

cat > CHANGELOG.md <<'EOF'
# Changelog

## [Unreleased]
### Added
- `summary()` for dashboard counts.

## [0.1.0]
### Added
- Create tasks, validate status transitions, detect overdue tasks.
EOF
git add -A; commit_as "${BOB[@]}" "docs: start a changelog"

# The fix that will later be cherry-picked to release/0.1.
# It touches create_task only, a region that is identical on release/0.1.
awk '
  { print }
  /"""Return a new task dict. Status always starts as TODO."""/ && !done {
    print "    title = (title or \"\").strip()"
    print "    if not title:"
    print "        raise ValueError(\"title is required\")"
    done=1
  }' tasks.py > tasks.tmp && mv tasks.tmp tasks.py
git add -A; commit_as "${ALICE[@]}" "fix: reject blank task titles (FR-3: title is required)"

# Changes format_task on main. A teammate's branch changes the same line -> conflict.
sed 's/    return "%s (%s)" % (task\["title"\], task\["status"\])/    return "[%s] %s" % (task["status"], task["title"])/' tasks.py > tasks.tmp && mv tasks.tmp tasks.py
git add -A; commit_as "${ALICE[@]}" "feat: show status first in format_task"

cat >> tasks.py <<'EOF'


def sort_by_due_date(task_list):
    """Tasks without a due date go last."""
    return sorted(task_list, key=lambda t: (t["due_date"] is None, t["due_date"] or 0))
EOF
git add -A; commit_as "${BOB[@]}" "feat: sort tasks by due date"

# --- teammate's feature branch, forked BEFORE format_task changed on main ----
git switch -q -c feature/due-date-in-format "$(git rev-parse HEAD~2)"
awk '
  /    return "%s \(%s\)" % \(task\["title"\], task\["status"\]\)/ {
    print "    due = task[\"due_date\"].isoformat() if task[\"due_date\"] else \"no due date\""
    print "    return \"%s (%s, due %s)\" % (task[\"title\"], task[\"status\"], due)"
    next
  }
  { print }' tasks.py > tasks.tmp && mv tasks.tmp tasks.py
git add -A; commit_as "${BOB[@]}" "feat: include due date in format_task"
git switch -q main

# ---------------------------------------------------------------------------
# 2. Publish to the bare "remote"
# ---------------------------------------------------------------------------
git init -q --bare "$REMOTE"
git -C "$REMOTE" symbolic-ref HEAD refs/heads/main
git remote add origin "$REMOTE"
git push -q origin main release/0.1 feature/due-date-in-format
git push -q origin v0.1.0

# ---------------------------------------------------------------------------
# 3. Your clone, with a local, messy, unpushed feature branch
# ---------------------------------------------------------------------------
cd "$TARGET"
git clone -q "$REMOTE" "$WORK"
cd "$WORK"
git config user.name "You"; git config user.email "you@example.com"
git config commit.gpgsign false; git config pull.rebase false

git switch -q -c feature/search main
cat > search.py <<'EOF'
"""Search tasks by keyword."""


def search(task_list, keyword):
    keyword = keyword.lower()
    return [t for t in task_list if keyword in t["title"].lower()]
EOF
git add -A; commit_as "${YOU[@]}" "wip"
cat >> search.py <<'EOF'


def search_descriptoin(task_list, keyword):
    keyword = keyword.lower()
    return [t for t in task_list if keyword in t["description"].lower()]
EOF
git add -A; commit_as "${YOU[@]}" "more stuff"
sed 's/search_descriptoin/search_description/' search.py > s.tmp && mv s.tmp search.py
git add -A; commit_as "${YOU[@]}" "fix typo"
cat > test_search.py <<'EOF'
import unittest

import search
import tasks


class SearchTest(unittest.TestCase):
    def test_search_is_case_insensitive(self):
        items = [tasks.create_task("Buy MILK"), tasks.create_task("Call mom")]
        self.assertEqual(["Buy MILK"], [t["title"] for t in search.search(items, "milk")])


if __name__ == "__main__":
    unittest.main()
EOF
git add -A; commit_as "${YOU[@]}" "tests"
git switch -q main

# ---------------------------------------------------------------------------
# 4. A teammate pushes while you were away (start-of-day sync exercise)
# ---------------------------------------------------------------------------
cd "$TARGET"
git clone -q "$REMOTE" "$MATE"
cd "$MATE"
git config user.name "${ALICE[0]}"; git config user.email "${ALICE[1]}"
git config commit.gpgsign false
cat >> CHANGELOG.md <<'EOF'

<!-- Alice: remember to update this file in every feature PR. -->
EOF
git add -A; commit_as "${ALICE[@]}" "docs: remind contributors to update the changelog"
git push -q origin main

# ---------------------------------------------------------------------------
# 5. Bisect helper (lives OUTSIDE the repo, like a bug-report reproduction)
# ---------------------------------------------------------------------------
cat > "$TARGET/check_overdue.py" <<'EOF'
"""Bug report #42: "Tasks due TODAY show up as overdue on the dashboard."

Exit code 0 = good commit (bug absent), 1 = bad commit (bug present),
125 = cannot test this commit (git bisect will skip it).
Run from inside the repo:  python3 ../check_overdue.py
"""
import os
import sys
from datetime import date

sys.path.insert(0, os.getcwd())
try:
    import tasks
except ImportError:
    sys.exit(125)
if not hasattr(tasks, "is_overdue"):
    sys.exit(125)

today = date(2026, 3, 1)
task = tasks.create_task("Due today", due_date=today)
if tasks.is_overdue(task, today):
    print("BAD: a task due today is reported as overdue")
    sys.exit(1)
print("GOOD: a task due today is not overdue")
sys.exit(0)
EOF

rm -rf "$SEED"

cat <<EOF

Git practice environment ready in: $TARGET

  remote.git/      the bare "origin" (stands in for GitHub)
  task-manager/    YOUR clone -> cd "$WORK"
  teammate/        Alice's clone (she just pushed a commit you do not have yet)
  check_overdue.py reproduction script for the git bisect exercise

Start with Exercise 1 in the lab README.
EOF
