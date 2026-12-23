"""Small input/output helpers shared by the qualitykit commands."""

from __future__ import annotations

import csv
import json
from pathlib import Path
from typing import Any


class InputError(ValueError):
    """Raised when an input file is missing data or is inconsistent."""


def read_csv(path: str | Path) -> list[dict[str, str]]:
    with open(path, newline="", encoding="utf-8") as fh:
        rows = [
            {(k or "").strip(): (v if isinstance(v, str) else "").strip() for k, v in row.items()}
            for row in csv.DictReader(fh)
        ]
    # Skip blank lines and comment rows (first cell starting with '#').
    return [r for r in rows if any(r.values()) and not next(iter(r.values()), "").startswith("#")]


def load_structured(path: str | Path) -> Any:
    """Load a JSON or YAML file. YAML needs the optional ``pyyaml`` package."""
    path = Path(path)
    text = path.read_text(encoding="utf-8")
    if path.suffix.lower() in {".yaml", ".yml"}:
        try:
            import yaml  # type: ignore
        except ImportError as exc:  # pragma: no cover - depends on environment
            raise InputError(
                f"{path} is YAML, which needs PyYAML: pip install -e '.[yaml]' "
                "(or convert the file to JSON)"
            ) from exc
        return yaml.safe_load(text)
    return json.loads(text)


def to_float(value: Any, what: str) -> float:
    try:
        return float(value)
    except (TypeError, ValueError) as exc:
        raise InputError(f"{what}: expected a number, got {value!r}") from exc


def markdown_table(headers: list[str], rows: list[list[Any]]) -> str:
    def cell(v: Any) -> str:
        if isinstance(v, float):
            return f"{v:.2f}"
        return str(v)

    lines = ["| " + " | ".join(headers) + " |", "|" + "|".join("---" for _ in headers) + "|"]
    lines += ["| " + " | ".join(cell(v) for v in row) + " |" for row in rows]
    return "\n".join(lines)


def text_table(headers: list[str], rows: list[list[Any]]) -> str:
    def cell(v: Any) -> str:
        if isinstance(v, float):
            return f"{v:.2f}"
        return str(v)

    str_rows = [[cell(v) for v in row] for row in rows]
    widths = [max(len(h), *(len(r[i]) for r in str_rows)) if str_rows else len(h) for i, h in enumerate(headers)]
    fmt = "  ".join("{:<%d}" % w for w in widths)
    out = [fmt.format(*headers), fmt.format(*("-" * w for w in widths))]
    out += [fmt.format(*r) for r in str_rows]
    return "\n".join(out)
