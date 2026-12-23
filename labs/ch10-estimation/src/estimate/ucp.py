"""Use Case Points (UCP), Gustav Karner's method, Chapter 10.

From the book's text:

    UUCP = sum(n_i * W_i)  over actors and use cases (n = count, W = weight)
    TCF  = 0.6  + 0.01 * sum(TF)      (the book gives C1 = 0.6, C2 = 0.01)
    EF   = 1.4  - 0.03 * sum(EF)      (the book gives C1 = 1.4, C2 = 0.03)
    UCP  = UUCP * TCF * EF
    Effort = UCP * hours per UCP      (Karner proposed 20 hours; that is the default)

The sums are sum(weight_k * rating_k) with ratings 0-5. The weight tables for
actors, use cases, the 13 technical factors and the 8 environmental factors are
not in the extracted text (the book shows the formulas as images); the tables
below are Karner's standard published values.
"""

from __future__ import annotations

from dataclasses import dataclass
from typing import Any

from estimate._io import InputError, to_float

ACTOR_WEIGHTS = {"simple": 1, "average": 2, "complex": 3}
USE_CASE_WEIGHTS = {"simple": 5, "average": 10, "complex": 15}

TECHNICAL_FACTORS: dict[str, tuple[str, float]] = {
    "T1": ("Distributed system", 2),
    "T2": ("Response time / performance objectives", 1),
    "T3": ("End-user efficiency", 1),
    "T4": ("Complex internal processing", 1),
    "T5": ("Reusable code", 1),
    "T6": ("Easy to install", 0.5),
    "T7": ("Easy to use", 0.5),
    "T8": ("Portable", 2),
    "T9": ("Easy to change", 1),
    "T10": ("Concurrent", 1),
    "T11": ("Special security features", 1),
    "T12": ("Direct access for third parties", 1),
    "T13": ("Special user training needed", 1),
}

ENVIRONMENT_FACTORS: dict[str, tuple[str, float]] = {
    "E1": ("Familiarity with the development process", 1.5),
    "E2": ("Application experience", 0.5),
    "E3": ("Object-oriented experience", 1),
    "E4": ("Lead analyst capability", 0.5),
    "E5": ("Motivation", 1),
    "E6": ("Stable requirements", 2),
    "E7": ("Part-time staff", -1),
    "E8": ("Difficult programming language", -1),
}

DEFAULT_HOURS_PER_UCP = 20.0


def classify_use_case(transactions: int) -> str:
    """Karner: up to 3 transactions is simple, 4-7 average, more than 7 complex."""
    if transactions < 1:
        raise InputError("a use case needs at least one transaction")
    return "simple" if transactions <= 3 else "average" if transactions <= 7 else "complex"


@dataclass
class UCPResult:
    uaw: float
    uucw: float
    tfactor: float
    efactor: float
    hours_per_ucp: float

    @property
    def uucp(self) -> float:
        return self.uaw + self.uucw

    @property
    def tcf(self) -> float:
        return 0.6 + 0.01 * self.tfactor

    @property
    def ef(self) -> float:
        return 1.4 - 0.03 * self.efactor

    @property
    def ucp(self) -> float:
        return self.uucp * self.tcf * self.ef

    @property
    def hours(self) -> float:
        return self.ucp * self.hours_per_ucp


def _weighted_sum(ratings: dict[str, Any], table: dict[str, tuple[str, float]], kind: str) -> float:
    missing = set(table) - set(ratings)
    unknown = set(ratings) - set(table)
    if unknown:
        raise InputError(f"unknown {kind} factor(s): {', '.join(sorted(unknown))}")
    if missing:
        raise InputError(f"missing {kind} factor rating(s): {', '.join(sorted(missing, key=lambda k: int(k[1:])))}")
    total = 0.0
    for key, (_, weight) in table.items():
        r = to_float(ratings[key], f"{kind} {key}")
        if not 0 <= r <= 5:
            raise InputError(f"{kind} {key}: rating must be 0-5")
        total += weight * r
    return total


def _weight(item: dict[str, Any], table: dict[str, int], kind: str) -> int:
    if kind == "use case" and "transactions" in item and "complexity" not in item:
        return table[classify_use_case(int(item["transactions"]))]
    cx = str(item.get("complexity", "")).lower()
    if cx not in table:
        raise InputError(f"{kind} {item.get('name')!r}: complexity must be simple, average or complex")
    return table[cx]


def compute(doc: dict[str, Any], hours_per_ucp: float | None = None) -> UCPResult:
    actors = doc.get("actors") or []
    use_cases = doc.get("use_cases") or []
    if not actors or not use_cases:
        raise InputError("UCP input needs 'actors' and 'use_cases' lists")
    uaw = sum(_weight(a, ACTOR_WEIGHTS, "actor") for a in actors)
    uucw = sum(_weight(u, USE_CASE_WEIGHTS, "use case") for u in use_cases)
    tf = _weighted_sum(doc.get("technical_factors") or {}, TECHNICAL_FACTORS, "technical")
    ef = _weighted_sum(doc.get("environment_factors") or {}, ENVIRONMENT_FACTORS, "environment")
    hp = hours_per_ucp if hours_per_ucp is not None else doc.get("hours_per_ucp", DEFAULT_HOURS_PER_UCP)
    return UCPResult(uaw, uucw, tf, ef, to_float(hp, "hours_per_ucp"))
