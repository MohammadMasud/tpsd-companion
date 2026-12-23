"""Change Oriented Testing (COT), Chapter 8.

The book's foundation for COT is a simple *Change-Functionality Impact Matrix*:
changes are the rows, functionalities are the columns, and an ``X`` at an
intersection marks an impact. The development team keeps a mapping of code
components to requirements (functionalities) and hands it to QA before every
test cycle, and the release note publishes the matrix.

Here the mapping is a CSV of ``path_pattern,functionality`` rows. Patterns use
shell-style wildcards (``*``, ``?``, ``[...]``), matched against the changed
file paths, so ``backend/src/**/auth/*`` or ``frontend/src/pages/Login*`` work.
``**`` is treated like ``*`` (it also matches ``/``).
"""

from __future__ import annotations

import fnmatch
import subprocess
from dataclasses import dataclass, field

from qualitykit._io import InputError


@dataclass
class ImpactMatrix:
    changes: list[str]
    functionalities: list[str]
    impacts: dict[str, set[str]] = field(default_factory=dict)  # change -> functionalities

    @property
    def impacted(self) -> list[str]:
        hit = set().union(*self.impacts.values()) if self.impacts else set()
        return [f for f in self.functionalities if f in hit]

    @property
    def unmapped(self) -> list[str]:
        return [c for c in self.changes if not self.impacts.get(c)]

    def to_markdown(self, only_impacted_columns: bool = False) -> str:
        cols = self.impacted if only_impacted_columns else self.functionalities
        header = "| Change \\ Functionality | " + " | ".join(cols) + " |"
        sep = "|---|" + "|".join(":-:" for _ in cols) + "|"
        lines = [header, sep]
        for change in self.changes:
            marks = ["X" if f in self.impacts.get(change, set()) else "" for f in cols]
            lines.append(f"| `{change}` | " + " | ".join(marks) + " |")
        return "\n".join(lines)


def parse_mapping(rows: list[dict[str, str]]) -> list[tuple[str, str]]:
    mapping = []
    for row in rows:
        pattern = row.get("path_pattern", "")
        func = row.get("functionality", "")
        if not pattern or not func:
            raise InputError("mapping file: every row needs 'path_pattern' and 'functionality'")
        mapping.append((pattern, func))
    if not mapping:
        raise InputError("mapping file is empty")
    return mapping


def _matches(path: str, pattern: str) -> bool:
    path = path.replace("\\", "/").removeprefix("./")
    pattern = pattern.replace("**/", "*").replace("**", "*")
    return fnmatch.fnmatchcase(path, pattern)


def build_matrix(mapping: list[tuple[str, str]], changed: list[str]) -> ImpactMatrix:
    functionalities: list[str] = []
    for _, func in mapping:
        if func not in functionalities:
            functionalities.append(func)
    changes = [c.strip() for c in changed if c.strip() and not c.strip().startswith("#")]
    changes = list(dict.fromkeys(changes))  # de-duplicate, keep order
    impacts = {c: {func for pattern, func in mapping if _matches(c, pattern)} for c in changes}
    return ImpactMatrix(changes=changes, functionalities=functionalities, impacts=impacts)


def git_changed_files(ref: str, repo: str | None = None) -> list[str]:
    """Return ``git diff --name-only <ref>`` as a list of paths."""
    cmd = ["git", "diff", "--name-only", ref]
    try:
        out = subprocess.run(cmd, cwd=repo, check=True, capture_output=True, text=True)
    except FileNotFoundError as exc:  # pragma: no cover - depends on environment
        raise InputError("git is not installed or not on PATH") from exc
    except subprocess.CalledProcessError as exc:
        raise InputError(f"git diff failed: {exc.stderr.strip()}") from exc
    return [line for line in out.stdout.splitlines() if line.strip()]
