"""Usage-Driven Testing, Chapter 8.

The book suggests surveying business users for their priority ranking of every
feature, then drawing a line "at, for the sake of the discussion, the third
quartile": the features inside that bucket are tested thoroughly and the rest
get a smoke test only.

How this tool reads that rule (an interpretation, verify against the book):

* Each respondent ranks features, where rank 1 is the most important.
* A feature's priority is its **mean rank** across respondents (lower = more used).
* The line is the ``q``-quantile of the mean ranks (``q = 0.75`` is the third
  quartile). Features whose mean rank is at or below the line are ``thorough``,
  the others are ``smoke``. With ``q = 0.75`` roughly the top three quarters are
  tested thoroughly. Pass ``q = 0.25`` if you read the rule as "only the top
  quarter is thorough".

If your survey collects scores instead (for example 1-5, higher = more used),
use ``higher_is_better=True``: the line is then the ``(1 - q)`` quantile of the
mean scores and features at or above it are thorough.
"""

from __future__ import annotations

from dataclasses import dataclass
from statistics import mean

from qualitykit._io import InputError, to_float


def quantile(values: list[float], q: float) -> float:
    """Linear-interpolation quantile (the same as numpy's default and Excel's QUARTILE.INC)."""
    if not values:
        raise InputError("no values to take a quantile of")
    if not 0 <= q <= 1:
        raise InputError("quantile must be between 0 and 1")
    xs = sorted(values)
    pos = (len(xs) - 1) * q
    lo = int(pos)
    hi = min(lo + 1, len(xs) - 1)
    return xs[lo] + (xs[hi] - xs[lo]) * (pos - lo)


@dataclass
class FeatureUsage:
    feature: str
    mean_value: float
    responses: int
    bucket: str = ""


@dataclass
class UsagePlan:
    features: list[FeatureUsage]
    line: float
    q: float
    higher_is_better: bool

    @property
    def thorough(self) -> list[FeatureUsage]:
        return [f for f in self.features if f.bucket == "thorough"]

    @property
    def smoke(self) -> list[FeatureUsage]:
        return [f for f in self.features if f.bucket == "smoke"]


def aggregate(rows: list[dict[str, str]], value_column: str = "rank") -> dict[str, list[float]]:
    """Group survey rows (``respondent,feature,<value_column>``) by feature."""
    by_feature: dict[str, list[float]] = {}
    for row in rows:
        feature = row.get("feature", "")
        if not feature:
            raise InputError("survey file: every row needs a 'feature'")
        if value_column not in row:
            raise InputError(f"survey file: missing column {value_column!r}")
        by_feature.setdefault(feature, []).append(to_float(row[value_column], f"{feature}/{value_column}"))
    if not by_feature:
        raise InputError("survey file is empty")
    return by_feature


def plan(by_feature: dict[str, list[float]], q: float = 0.75, higher_is_better: bool = False) -> UsagePlan:
    features = [FeatureUsage(f, mean(v), len(v)) for f, v in by_feature.items()]
    values = [f.mean_value for f in features]
    if higher_is_better:
        line = quantile(values, 1 - q)
        for f in features:
            f.bucket = "thorough" if f.mean_value >= line - 1e-9 else "smoke"
        features.sort(key=lambda f: (-f.mean_value, f.feature))
    else:
        line = quantile(values, q)
        for f in features:
            f.bucket = "thorough" if f.mean_value <= line + 1e-9 else "smoke"
        features.sort(key=lambda f: (f.mean_value, f.feature))
    return UsagePlan(features=features, line=line, q=q, higher_is_better=higher_is_better)
