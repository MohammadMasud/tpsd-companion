"""Function Point Analysis (FPA), Chapter 10.

The book: size software by counting its *externals* instead of lines of code.
There are five types: external inputs (EI), external outputs (EO), external
inquiries (EQ), internal logical files (ILF, "internal data files") and external
interface files (EIF). A value adjustment multiplier built from 14 general system
characteristics (GSCs), each rated 0-5, turns the unadjusted count into function
points.

RECONSTRUCTED, verify against the book: the adjustment formula is an image in
the PDF. This module uses the standard IFPUG form:

    UFP = sum(count * weight)                 weights below, by type and complexity
    VAF = 0.65 + 0.01 * sum(V_i)              V_i = 0..5 for the 14 GSCs, so 0.65..1.35
    FP  = UFP * VAF

The book calls the factor the Value Adjustment Multiplier (VAM); IFPUG calls it
the Value Adjustment Factor (VAF). They are the same thing.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Any

from estimate._io import InputError, to_float

COMPLEXITIES = ("low", "average", "high")

WEIGHTS: dict[str, tuple[int, int, int]] = {
    "EI": (3, 4, 6),
    "EO": (4, 5, 7),
    "EQ": (3, 4, 6),
    "ILF": (7, 10, 15),
    "EIF": (5, 7, 10),
}

TYPE_NAMES = {
    "EI": "External inputs",
    "EO": "External outputs",
    "EQ": "External inquiries",
    "ILF": "Internal logical files",
    "EIF": "External interface files",
}

GSC = (
    "Data communications",
    "Distributed data processing",
    "Performance",
    "Heavily used configuration",
    "Transaction rate",
    "Online data entry",
    "End-user efficiency",
    "Online update",
    "Complex processing",
    "Reusability",
    "Installation ease",
    "Operational ease",
    "Multiple sites",
    "Facilitate change",
)


@dataclass
class FPAResult:
    counts: dict[str, dict[str, int]]
    ufp: int
    gsc_total: int
    vaf: float
    functions: list[dict[str, str]] = field(default_factory=list)
    hours_per_fp: float | None = None

    @property
    def fp(self) -> float:
        return self.ufp * self.vaf

    @property
    def hours(self) -> float | None:
        return None if self.hours_per_fp is None else self.fp * self.hours_per_fp


def vaf(gsc_ratings: list[int] | dict[str, int]) -> tuple[int, float]:
    ratings = list(gsc_ratings.values()) if isinstance(gsc_ratings, dict) else list(gsc_ratings)
    if isinstance(gsc_ratings, dict):
        unknown = set(gsc_ratings) - set(GSC)
        if unknown:
            raise InputError(f"unknown GSC name(s): {', '.join(sorted(unknown))}")
    if len(ratings) != len(GSC):
        raise InputError(f"FPA needs ratings for all 14 general system characteristics, got {len(ratings)}")
    for r in ratings:
        if not (isinstance(r, (int, float)) and 0 <= r <= 5 and float(r).is_integer()):
            raise InputError(f"GSC ratings must be whole numbers 0-5, got {r!r}")
    total = int(sum(ratings))
    return total, 0.65 + 0.01 * total


def unadjusted(counts: dict[str, dict[str, int]]) -> int:
    total = 0
    for t, by_cx in counts.items():
        if t not in WEIGHTS:
            raise InputError(f"unknown function type {t!r}; use {', '.join(WEIGHTS)}")
        for cx, n in by_cx.items():
            if cx not in COMPLEXITIES:
                raise InputError(f"{t}: complexity must be low, average or high, got {cx!r}")
            if n < 0:
                raise InputError(f"{t}/{cx}: count must not be negative")
            total += n * WEIGHTS[t][COMPLEXITIES.index(cx)]
    return total


def count_functions(functions: list[dict[str, Any]]) -> dict[str, dict[str, int]]:
    counts: dict[str, dict[str, int]] = {t: {c: 0 for c in COMPLEXITIES} for t in WEIGHTS}
    for f in functions:
        t = str(f.get("type", "")).upper()
        cx = str(f.get("complexity", "average")).lower()
        if t not in WEIGHTS:
            raise InputError(f"function {f.get('name')!r}: unknown type {t!r}")
        if cx not in COMPLEXITIES:
            raise InputError(f"function {f.get('name')!r}: unknown complexity {cx!r}")
        counts[t][cx] += 1
    return counts


def compute(doc: dict[str, Any], hours_per_fp: float | None = None) -> FPAResult:
    functions = doc.get("functions") or []
    if functions:
        counts = count_functions(functions)
    elif "counts" in doc:
        counts = {t.upper(): {c.lower(): int(n) for c, n in v.items()} for t, v in doc["counts"].items()}
    else:
        raise InputError("FPA input needs 'functions' (a list) or 'counts' (by type and complexity)")
    if "gsc" not in doc:
        raise InputError("FPA input needs 'gsc': the 14 general system characteristic ratings")
    gsc_total, factor = vaf(doc["gsc"])
    hp = hours_per_fp if hours_per_fp is not None else doc.get("hours_per_fp")
    return FPAResult(counts, unadjusted(counts), gsc_total, factor, functions,
                     None if hp is None else to_float(hp, "hours_per_fp"))
