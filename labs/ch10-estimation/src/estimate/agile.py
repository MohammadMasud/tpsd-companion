"""Velocity forecasts, the cone of uncertainty, Delphi rounds and bottom-up heuristics.

Book references (Chapter 10):

* User Story Points: relative sizing (Fibonacci or T-shirt), estimated by the
  whole team; there is no direct link between points and person-hours, so a
  forecast comes from the team's own velocity. Chapter 6 adds that velocity is
  used to forecast how long delivery may take.
* The cone of uncertainty: early estimates carry a wide error band that narrows
  only as unknowns become known. Present ranges, plus-minus qualifiers and
  confidence levels, never one golden number.
* Delphi method: select experts, brief them, collate their estimates, then
  converge and finalise.
* Heuristic, bottom-up: estimate at the most granular level and roll up; give
  best-case and worst-case figures and use their average as the target
  (best practices 1, 2 and 8).
"""

from __future__ import annotations

import math
from dataclasses import dataclass, field
from statistics import mean, median, pstdev

from estimate._io import InputError, to_float

# --------------------------------------------------------------------- velocity


@dataclass
class VelocityForecast:
    velocities: list[float]
    remaining_points: float

    @property
    def low(self) -> float:
        return min(self.velocities)

    @property
    def average(self) -> float:
        return mean(self.velocities)

    @property
    def high(self) -> float:
        return max(self.velocities)

    def sprints(self, velocity: float) -> int:
        if velocity <= 0:
            raise InputError("velocity must be positive to forecast")
        return math.ceil(self.remaining_points / velocity - 1e-9)

    @property
    def best_case(self) -> int:  # highest velocity -> fewest sprints
        return self.sprints(self.high)

    @property
    def likely(self) -> int:
        return self.sprints(self.average)

    @property
    def worst_case(self) -> int:  # lowest velocity -> most sprints
        return self.sprints(self.low)


def velocity_forecast(velocities: list[float], remaining_points: float, last: int | None = None) -> VelocityForecast:
    if not velocities:
        raise InputError("need at least one past sprint velocity")
    if remaining_points < 0:
        raise InputError("remaining points must not be negative")
    if last:
        velocities = velocities[-last:]
    return VelocityForecast(list(velocities), remaining_points)


# ----------------------------------------------------------- cone of uncertainty

# Multipliers from McConnell, *Software Estimation: Demystifying the Black Art*
# (2006), which the book cites. The book reproduces the cone as a figure only.
CONE_PHASES: list[tuple[str, str, float, float]] = [
    ("initial-concept", "Initial concept", 0.25, 4.0),
    ("approved-definition", "Approved product definition", 0.5, 2.0),
    ("requirements", "Requirements complete", 0.67, 1.5),
    ("ui-design", "User interface design complete", 0.8, 1.25),
    ("detailed-design", "Detailed design complete", 0.9, 1.1),
    ("software-complete", "Software complete", 1.0, 1.0),
]


def cone(estimate: float, phase: str | None = None) -> list[tuple[str, str, float, float]]:
    """Return ``(key, label, low, high)`` ranges for ``estimate`` at each phase (or one phase)."""
    if estimate <= 0:
        raise InputError("the point estimate must be positive")
    rows = [(k, label, estimate * lo, estimate * hi) for k, label, lo, hi in CONE_PHASES]
    if phase:
        rows = [r for r in rows if r[0] == phase]
        if not rows:
            raise InputError(f"unknown phase {phase!r}; use one of {', '.join(p[0] for p in CONE_PHASES)}")
    return rows


# ----------------------------------------------------------------------- Delphi


@dataclass
class DelphiRound:
    number: int
    estimates: dict[str, float]

    @property
    def values(self) -> list[float]:
        return list(self.estimates.values())

    @property
    def median(self) -> float:
        return median(self.values)

    @property
    def mean(self) -> float:
        return mean(self.values)

    @property
    def spread(self) -> float:
        """(max - min) / median: the width of the range relative to the middle."""
        return (max(self.values) - min(self.values)) / self.median if self.median else 0.0

    @property
    def cv(self) -> float:
        """Coefficient of variation (population standard deviation / mean)."""
        return pstdev(self.values) / self.mean if self.mean else 0.0

    def outliers(self, tolerance: float = 0.25) -> list[str]:
        """Experts more than ``tolerance`` (25%) away from the median; ask them to explain."""
        m = self.median
        return [e for e, v in self.estimates.items() if m and abs(v - m) / m > tolerance]


@dataclass
class DelphiResult:
    rounds: list[DelphiRound] = field(default_factory=list)
    threshold: float = 0.15

    @property
    def final(self) -> DelphiRound:
        return self.rounds[-1]

    @property
    def converged(self) -> bool:
        return self.final.cv <= self.threshold


def delphi(rows: list[dict[str, str]], threshold: float = 0.15) -> DelphiResult:
    """Group ``round,expert,estimate`` rows into rounds."""
    by_round: dict[int, dict[str, float]] = {}
    for r in rows:
        try:
            n = int(r["round"])
        except (KeyError, ValueError) as exc:
            raise InputError("Delphi file needs integer 'round' values") from exc
        expert = r.get("expert") or f"expert{len(by_round.get(n, {})) + 1}"
        value = to_float(r.get("estimate"), f"round {n} / {expert}")
        if value <= 0:
            raise InputError(f"round {n} / {expert}: estimates must be positive")
        by_round.setdefault(n, {})[expert] = value
    if not by_round:
        raise InputError("Delphi file is empty")
    return DelphiResult([DelphiRound(n, by_round[n]) for n in sorted(by_round)], threshold)


# ------------------------------------------------------------ bottom-up heuristic


@dataclass
class BottomUp:
    items: list[tuple[str, float, float]]  # (item, best, worst)

    @property
    def best(self) -> float:
        return sum(b for _, b, _ in self.items)

    @property
    def worst(self) -> float:
        return sum(w for _, _, w in self.items)

    @property
    def target(self) -> float:
        """Book best practice 1: the average of the best and worst cases."""
        return (self.best + self.worst) / 2


def bottom_up(rows: list[dict[str, str]]) -> BottomUp:
    items = []
    for r in rows:
        name = r.get("item") or r.get("task") or "?"
        best, worst = to_float(r.get("best"), f"{name} best"), to_float(r.get("worst"), f"{name} worst")
        if best < 0 or worst < best:
            raise InputError(f"{name}: need 0 <= best <= worst")
        items.append((name, best, worst))
    if not items:
        raise InputError("bottom-up file is empty")
    return BottomUp(items)
