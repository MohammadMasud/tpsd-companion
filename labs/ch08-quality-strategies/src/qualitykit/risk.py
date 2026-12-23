"""Risk-Weighted Testing (RWT), Chapter 8, "Alternative strategies of Software Testing".

The book's idea: score the risk of every functionality on several dimensions,
rank the functionalities into an ordered list, then use that list pragmatically:

* when **time** is the constraint, start at the top and go down the list in order
  until the time runs out;
* when the team must test **as few functionalities as possible**, draw a line
  where the most risk is covered with the least effort (the Pareto principle).

The risk score here is a weighted sum, ``score = sum(weight_d * rating_d)``, over
the dimensions you choose (for example business impact, likelihood of failure,
complexity and change frequency), each rated on the same scale (1-5 by default).
"""

from __future__ import annotations

from dataclasses import dataclass, field

from qualitykit._io import InputError, to_float

#: Column that holds the effort needed to test a feature (optional).
EFFORT_COLUMN = "test_hours"
NAME_COLUMN = "feature"


@dataclass
class RankedFeature:
    feature: str
    score: float
    hours: float | None
    ratings: dict[str, float] = field(default_factory=dict)
    rank: int = 0
    share: float = 0.0  # this feature's share of total risk, 0-100
    cumulative: float = 0.0  # cumulative share of total risk, 0-100
    cumulative_hours: float | None = None
    selected: bool = True


@dataclass
class RiskPlan:
    features: list[RankedFeature]
    total_risk: float
    cutoff_reason: str | None = None

    @property
    def selected(self) -> list[RankedFeature]:
        return [f for f in self.features if f.selected]

    @property
    def covered_risk(self) -> float:
        return sum(f.share for f in self.selected)

    @property
    def selected_hours(self) -> float | None:
        hrs = [f.hours for f in self.selected]
        if any(h is None for h in hrs):
            return None
        return sum(hrs)  # type: ignore[arg-type]


def parse_weights(rows: list[dict[str, str]]) -> dict[str, float]:
    """Read a ``dimension,weight`` table into a dict."""
    weights: dict[str, float] = {}
    for row in rows:
        dim = row.get("dimension", "")
        if not dim:
            raise InputError("weights file: every row needs a 'dimension'")
        w = to_float(row.get("weight"), f"weight of {dim}")
        if w < 0:
            raise InputError(f"weight of {dim} must not be negative")
        weights[dim] = w
    if not weights or sum(weights.values()) == 0:
        raise InputError("weights file: at least one positive weight is needed")
    return weights


def score_features(
    rows: list[dict[str, str]],
    weights: dict[str, float],
    scale: tuple[float, float] = (1, 5),
) -> list[RankedFeature]:
    """Compute a weighted risk score for each feature row."""
    lo, hi = scale
    features: list[RankedFeature] = []
    for row in rows:
        name = row.get(NAME_COLUMN)
        if not name:
            raise InputError(f"features file: every row needs a '{NAME_COLUMN}' column")
        ratings: dict[str, float] = {}
        for dim in weights:
            if dim not in row or row[dim] == "":
                raise InputError(f"feature {name!r} has no rating for dimension {dim!r}")
            r = to_float(row[dim], f"{name}/{dim}")
            if not lo <= r <= hi:
                raise InputError(f"feature {name!r}: {dim}={r} is outside the scale {lo:g}-{hi:g}")
            ratings[dim] = r
        hours = to_float(row[EFFORT_COLUMN], f"{name}/{EFFORT_COLUMN}") if row.get(EFFORT_COLUMN) else None
        score = sum(weights[d] * ratings[d] for d in weights)
        features.append(RankedFeature(feature=name, score=score, hours=hours, ratings=ratings))
    return features


def rank(features: list[RankedFeature]) -> RiskPlan:
    """Sort by score (highest first) and fill in rank, share and cumulative figures."""
    ordered = sorted(features, key=lambda f: (-f.score, f.feature))
    total = sum(f.score for f in ordered)
    cum = 0.0
    cum_hours: float | None = 0.0
    for i, f in enumerate(ordered, start=1):
        f.rank = i
        f.share = 100.0 * f.score / total if total else 0.0
        cum += f.share
        f.cumulative = cum
        if cum_hours is not None and f.hours is not None:
            cum_hours += f.hours
        else:
            cum_hours = None
        f.cumulative_hours = cum_hours
    return RiskPlan(features=ordered, total_risk=total)


def apply_time_budget(plan: RiskPlan, hours: float) -> RiskPlan:
    """Go down the ranked list in order and stop when the next feature does not fit.

    This follows the book: with a time constraint the QA team starts at the
    top-ranked functionality and goes through the list sequentially.
    """
    if any(f.hours is None for f in plan.features):
        raise InputError(f"a time budget needs a '{EFFORT_COLUMN}' value for every feature")
    used = 0.0
    stopped = False
    for f in plan.features:
        if not stopped and used + (f.hours or 0) <= hours:
            used += f.hours or 0
            f.selected = True
        else:
            stopped = True
            f.selected = False
    plan.cutoff_reason = f"time budget of {hours:g} h (used {used:g} h)"
    return plan


def apply_pareto(plan: RiskPlan, cover_percent: float) -> RiskPlan:
    """Select the shortest top-of-list prefix whose cumulative risk reaches ``cover_percent``."""
    if not 0 < cover_percent <= 100:
        raise InputError("--pareto must be between 0 and 100")
    reached = False
    for f in plan.features:
        f.selected = not reached
        if f.cumulative >= cover_percent - 1e-9:
            reached = True
    plan.cutoff_reason = f"Pareto line at {cover_percent:g}% of total risk"
    return plan
