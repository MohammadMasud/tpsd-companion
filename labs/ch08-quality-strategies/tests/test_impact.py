import subprocess

import pytest

from qualitykit import impact

MAPPING = [
    ("backend/*/auth/*", "Log in"),
    ("backend/*/common/DateUtils.java", "Overdue highlight"),
    ("backend/*/common/DateUtils.java", "Dashboard"),
    ("frontend/src/pages/Dashboard*", "Dashboard"),
]


def test_matrix_marks_impacts_and_lists_retests():
    m = impact.build_matrix(MAPPING, [
        "backend/src/main/java/com/x/common/DateUtils.java",
        "frontend/src/pages/DashboardPage.tsx",
        "README.md",
    ])
    assert m.functionalities == ["Log in", "Overdue highlight", "Dashboard"]
    assert m.impacted == ["Overdue highlight", "Dashboard"]
    assert m.unmapped == ["README.md"]
    md = m.to_markdown()
    assert md.splitlines()[0] == "| Change \\ Functionality | Log in | Overdue highlight | Dashboard |"
    assert "| `backend/src/main/java/com/x/common/DateUtils.java` |  | X | X |" in md


def test_duplicates_and_comments_are_ignored():
    m = impact.build_matrix(MAPPING, ["# note", "a.txt", "a.txt", "  "])
    assert m.changes == ["a.txt"]


def test_double_star_and_dot_slash():
    m = impact.build_matrix([("docs/**/*.md", "Docs")], ["./docs/guide/intro.md"])
    assert m.impacted == ["Docs"]


def test_git_diff(tmp_path):
    def git(*args):
        subprocess.run(["git", *args], cwd=tmp_path, check=True, capture_output=True)

    try:
        git("init", "-q")
    except (FileNotFoundError, subprocess.CalledProcessError):
        pytest.skip("git not available")
    git("config", "user.email", "lab@example.com")
    git("config", "user.name", "Lab")
    (tmp_path / "a.txt").write_text("1")
    git("add", ".")
    git("commit", "-qm", "first")
    (tmp_path / "a.txt").write_text("2")
    assert impact.git_changed_files("HEAD", repo=str(tmp_path)) == ["a.txt"]
