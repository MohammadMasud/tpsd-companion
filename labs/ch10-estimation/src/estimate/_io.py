"""Shared input/output helpers."""

from __future__ import annotations

import csv
import json
from pathlib import Path
from typing import Any


class InputError(ValueError):
    """Raised for missing or inconsistent input."""


def read_csv(path: str | Path) -> list[dict[str, str]]:
    with open(path, newline="", encoding="utf-8") as fh:
        rows = [{(k or "").strip(): (v if isinstance(v, str) else "").strip() for k, v in r.items()} for r in csv.DictReader(fh)]
    return [r for r in rows if any(r.values()) and not next(iter(r.values()), "").startswith("#")]


def load_structured(path: str | Path) -> Any:
    """Load JSON, or YAML when PyYAML is installed."""
    path = Path(path)
    text = path.read_text(encoding="utf-8")
    if path.suffix.lower() in {".yaml", ".yml"}:
        try:
            import yaml  # type: ignore
        except ImportError as exc:  # pragma: no cover
            raise InputError(f"{path} is YAML, which needs PyYAML: pip install -e '.[yaml]'") from exc
        return yaml.safe_load(text)
    return json.loads(text)


def to_float(value: Any, what: str) -> float:
    try:
        return float(value)
    except (TypeError, ValueError) as exc:
        raise InputError(f"{what}: expected a number, got {value!r}") from exc


def text_table(headers: list[str], rows: list[list[Any]]) -> str:
    def cell(v: Any) -> str:
        return f"{v:,.2f}" if isinstance(v, float) else str(v)

    srows = [[cell(v) for v in r] for r in rows]
    widths = [max([len(h)] + [len(r[i]) for r in srows]) for i, h in enumerate(headers)]
    fmt = "  ".join("{:<%d}" % w for w in widths)
    return "\n".join([fmt.format(*headers), fmt.format(*("-" * w for w in widths))] + [fmt.format(*r) for r in srows])
