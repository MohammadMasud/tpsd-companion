#!/usr/bin/env bash
# Verifies that setup.sh builds the playground and that every scenario in the
# README behaves as described. Usage: tests/test_setup.sh
set -euo pipefail

LAB_DIR="$(cd "$(dirname "$0")/.." && pwd)"
TMP="$(mktemp -d "${TMPDIR:-/tmp}/ch04-test.XXXXXX")"
trap 'rm -rf "$TMP"' EXIT
export GIT_CONFIG_NOSYSTEM=1 GIT_TERMINAL_PROMPT=0 GIT_EDITOR=true GIT_MERGE_AUTOEDIT=no

PASS=0
ok()   { PASS=$((PASS + 1)); echo "ok   - $1"; }
fail() { echo "FAIL - $1" >&2; exit 1; }
check() { local desc="$1"; shift; if "$@" >/dev/null 2>&1; then ok "$desc"; else fail "$desc"; fi; }

PY=python3; command -v python3 >/dev/null || PY=python

# ---- 1. setup runs cleanly -------------------------------------------------
bash "$LAB_DIR/setup.sh" "$TMP/gp" > "$TMP/setup.log" 2>&1 || { cat "$TMP/setup.log"; fail "setup.sh exits 0"; }
ok "setup.sh exits 0"
check "setup.sh prints no warnings or errors" bash -c "! grep -Eiq 'error|warning|fatal|awk:' '$TMP/setup.log'"
check "refuses to overwrite an existing directory" bash -c "! bash '$LAB_DIR/setup.sh' '$TMP/gp' >/dev/null 2>&1"

W="$TMP/gp/task-manager"
cd "$W"
git config user.name Tester; git config user.email tester@example.com

check "bare remote exists" test -f "$TMP/gp/remote.git/HEAD"
check "check_overdue.py exists" test -f "$TMP/gp/check_overdue.py"
check "main has 13 commits locally" test "$(git rev-list --count main)" -eq 13
check "tag v0.1.0 exists" git rev-parse -q --verify refs/tags/v0.1.0
check "remote branches exist" bash -c "git branch -r | grep -q origin/release/0.1 && git branch -r | grep -q origin/feature/due-date-in-format"
check "feature/search has 4 unpushed commits" test "$(git rev-list --count main..feature/search)" -eq 4
check "unit tests pass on main" $PY -m unittest -q

# ---- 2. start-of-day sync: you are behind by one commit --------------------
git fetch -q origin
check "local main is 1 commit behind origin/main" test "$(git rev-list --count main..origin/main)" -eq 1
git pull -q --ff-only origin main
check "fast-forward pull works" test "$(git rev-list --count main..origin/main)" -eq 0

# ---- 3. guaranteed merge conflict -----------------------------------------
git switch -q -c merge-test main
if git merge --no-edit origin/feature/due-date-in-format >/dev/null 2>&1; then
  fail "merging feature/due-date-in-format conflicts"
fi
check "merging feature/due-date-in-format conflicts in tasks.py" bash -c "git diff --name-only --diff-filter=U | grep -qx tasks.py"
check "conflict markers present" grep -q '^<<<<<<<' tasks.py
# resolve: keep status first AND show the due date
$PY - <<'PY'
import re
src = open("tasks.py").read()
resolved = '''    due = task["due_date"].isoformat() if task["due_date"] else "no due date"
    return "[%s] %s (due %s)" % (task["status"], task["title"], due)
'''
src = re.sub(r"<<<<<<< .*?\n.*?>>>>>>> [^\n]*\n", resolved, src, flags=re.S)
open("tasks.py", "w").write(src)
PY
git add tasks.py && git commit -q --no-edit
check "resolved merge has no markers and tests pass" bash -c "! grep -q '<<<<<<<' tasks.py && $PY -m unittest -q 2>/dev/null"
git switch -q main

# ---- 4. rebase vs merge: feature/search rebases cleanly ---------------------
git switch -q feature/search
git rebase -q main
check "feature/search rebases onto main without conflicts" test "$(git rev-list --count feature/search..main)" -eq 0
check "tests pass after rebase" $PY -m unittest -q
# scripted version of the interactive-rebase cleanup (squash 4 -> 1)
git reset -q --soft main
git commit -q -m "feat(search): add keyword search over title and description"
check "squashed to a single commit" test "$(git rev-list --count main..feature/search)" -eq 1
git switch -q main

# ---- 5. cherry-pick the hotfix onto release/0.1 -----------------------------
FIX="$(git log --format=%H --grep='^fix: reject blank task titles' main)"
check "fix commit found on main" test -n "$FIX"
git switch -q -c release/0.1 origin/release/0.1
git cherry-pick -x "$FIX" >/dev/null 2>&1 || fail "cherry-pick applies cleanly"
ok "cherry-pick applies cleanly"
check "release branch now rejects blank titles" $PY -c "
import tasks
try:
    tasks.create_task('   ')
except ValueError:
    raise SystemExit(0)
raise SystemExit(1)"
check "release branch does NOT contain the overdue bug" $PY ../check_overdue.py
git tag -a v0.1.1 -m "Hotfix 0.1.1"
check "v0.1.1 tag created" git rev-parse -q --verify refs/tags/v0.1.1
git switch -q main

# ---- 6. bisect finds the planted bug ----------------------------------------
check "bug is present on main" bash -c "! $PY ../check_overdue.py >/dev/null"
git bisect start main v0.1.0 >/dev/null 2>&1
git bisect run $PY ../check_overdue.py > "$TMP/bisect.log" 2>&1 || true
FIRST_BAD="$(git log -1 --format=%s refs/bisect/bad)"
git bisect reset >/dev/null 2>&1
check "bisect blames 'refactor: simplify date comparison in is_overdue'" \
  test "$FIRST_BAD" = "refactor: simplify date comparison in is_overdue"

# ---- 7. --force recreates -------------------------------------------------
cd "$TMP"
bash "$LAB_DIR/setup.sh" --force "$TMP/gp" >/dev/null 2>&1
check "--force recreates the playground" test "$(git -C "$TMP/gp/task-manager" rev-list --count main)" -eq 13

echo "All $PASS checks passed."
