"""Software Confidence Index (SCI), Chapter 8, "Quantifying the quality of the software".

What the book specifies (summarised):

* Two kinds of factors: **technical** factors (code quality, defect density,
  effective unit-test coverage, design practice, secure coding, load-test
  benchmark, ...) and **business** factors (an end-user experience survey).
* Each technical factor has threshold values that turn its measured value into
  a point from 1 to 5. The book's example: defect density under 2 per 1,000 LOC
  earns 5, between 20 and 25 earns 1, and points between 1 and 5 cover the
  in-between values.
* Each business factor is a survey question answered from 1 (extremely
  dissatisfied / completely disagree) to 5 (extremely satisfied / agree).
* Each set of factors has weights, and the weights of each set sum to 10.
* For both sets, a factor scores 0 if its value is outside the accepted range.
* Technical and business sides get equal weight by default, but an
  organisation may tilt the balance.
* The SCI is expressed on a percentage scale (the book's examples: 85, 75, 55).

RECONSTRUCTED, verify against the book: the final SCI equation is an image in
the PDF and is missing from the text. This module uses

    T   = sum(w_i * p_i)  over technical factors   (0..50, because sum(w)=10, p<=5)
    B   = sum(w_j * p_j)  over business factors    (0..50)
    SCI = 2 * (alpha * T + (1 - alpha) * B)        (0..100)

with ``alpha = 0.5`` by default (equal weight), which gives SCI = T + B. It is
the simplest form that matches every stated property: weights of 10, points of
0-5, equal sides, and a 0-100 result.

Also an interpretation: when a technical factor gives ``best`` and ``worst``
values instead of explicit ``bands``, its point is interpolated linearly from 1
(at ``worst``) to 5 (at ``best``) and clipped to 1-5.
"""

from __future__ import annotations

import csv
import os
from dataclasses import dataclass, field
from pathlib import Path
from statistics import mean
from typing import Any

from qualitykit._io import InputError, to_float

WEIGHT_TOTAL = 10.0
MAX_POINT = 5.0
HISTORY_FIELDS = ["release", "date", "technical", "business", "alpha", "sci"]


@dataclass
class FactorScore:
    name: str
    kind: str  # "technical" or "business"
    value: float
    weight: float
    point: float
    note: str = ""

    @property
    def contribution(self) -> float:
        return self.weight * self.point


@dataclass
class SCIResult:
    release: str
    date: str
    alpha: float
    technical: list[FactorScore] = field(default_factory=list)
    business: list[FactorScore] = field(default_factory=list)

    @property
    def technical_total(self) -> float:
        return sum(f.contribution for f in self.technical)

    @property
    def business_total(self) -> float:
        return sum(f.contribution for f in self.business)

    @property
    def sci(self) -> float:
        return 2 * (self.alpha * self.technical_total + (1 - self.alpha) * self.business_total)


def _range(spec: dict[str, Any], default: tuple[float, float] | None, name: str) -> tuple[float, float] | None:
    rng = spec.get("accepted_range", default)
    if rng is None:
        return None
    if not isinstance(rng, (list, tuple)) or len(rng) != 2:
        raise InputError(f"{name}: accepted_range must be [low, high]")
    lo, hi = to_float(rng[0], f"{name} range"), to_float(rng[1], f"{name} range")
    if lo > hi:
        raise InputError(f"{name}: accepted_range low is above high")
    return lo, hi


def technical_point(spec: dict[str, Any]) -> tuple[float, float, str]:
    """Return ``(value, point, note)`` for one technical factor specification."""
    name = spec.get("name", "?")
    value = to_float(spec.get("value"), f"{name} value")
    rng = _range(spec, None, name)
    if rng and not rng[0] <= value <= rng[1]:
        return value, 0.0, f"outside accepted range {rng[0]:g}-{rng[1]:g}"

    higher_is_better = bool(spec.get("higher_is_better", False))
    if "bands" in spec:
        # bands: list of [threshold, point]. For lower-is-better factors the first
        # band whose threshold the value does not exceed wins (value <= threshold);
        # for higher-is-better factors the first band the value reaches wins.
        bands = [(to_float(t, f"{name} band"), to_float(p, f"{name} band")) for t, p in spec["bands"]]
        for threshold, point in bands:
            if (value >= threshold) if higher_is_better else (value <= threshold):
                return value, point, "band"
        return value, 0.0, "beyond the last band"

    if "best" in spec and "worst" in spec:
        best, worst = to_float(spec["best"], f"{name} best"), to_float(spec["worst"], f"{name} worst")
        if best == worst:
            raise InputError(f"{name}: best and worst must differ")
        frac = (value - worst) / (best - worst)  # 0 at worst, 1 at best (sign-safe)
        point = 1 + 4 * frac
        return value, max(1.0, min(MAX_POINT, point)), "interpolated"

    if "point" in spec:  # a point already judged by the team
        point = to_float(spec["point"], f"{name} point")
        if not 0 <= point <= MAX_POINT:
            raise InputError(f"{name}: point must be 0-5")
        return value, point, "given"

    raise InputError(f"{name}: give 'bands', 'best'+'worst', or 'point'")


def business_point(spec: dict[str, Any]) -> tuple[float, float, str]:
    """Average the 1-5 survey responses; 0 if the average is outside the accepted range."""
    name = spec.get("question") or spec.get("name", "?")
    if "responses" in spec:
        responses = [to_float(r, f"{name} response") for r in spec["responses"]]
        if not responses:
            raise InputError(f"{name}: no survey responses")
        for r in responses:
            if not 1 <= r <= 5:
                raise InputError(f"{name}: survey responses must be 1-5, got {r:g}")
        value = mean(responses)
        note = f"mean of {len(responses)} responses"
    else:
        value = to_float(spec.get("score"), f"{name} score")
        if not 1 <= value <= 5:
            raise InputError(f"{name}: score must be 1-5")
        note = "given score"
    rng = _range(spec, (1, 5), name)
    assert rng is not None
    if not rng[0] <= value <= rng[1]:
        return value, 0.0, f"outside accepted range {rng[0]:g}-{rng[1]:g}"
    return value, value, note


def _check_weights(factors: list[dict[str, Any]], kind: str) -> None:
    if not factors:
        raise InputError(f"no {kind} factors given")
    total = sum(to_float(f.get("weight"), f"{kind} weight") for f in factors)
    if abs(total - WEIGHT_TOTAL) > 1e-6:
        raise InputError(f"{kind} weights sum to {total:g}; the book requires them to sum to 10")


def compute(doc: dict[str, Any]) -> SCIResult:
    if not isinstance(doc, dict):
        raise InputError("SCI file must be a mapping with 'technical' and 'business' lists")
    alpha = to_float(doc.get("alpha", 0.5), "alpha")
    if not 0 <= alpha <= 1:
        raise InputError("alpha (technical share) must be between 0 and 1")
    tech_specs = doc.get("technical") or []
    biz_specs = doc.get("business") or []
    _check_weights(tech_specs, "technical")
    _check_weights(biz_specs, "business")

    result = SCIResult(release=str(doc.get("release", "")), date=str(doc.get("date", "")), alpha=alpha)
    for spec in tech_specs:
        value, point, note = technical_point(spec)
        result.technical.append(FactorScore(spec.get("name", "?"), "technical", value, float(spec["weight"]), point, note))
    for spec in biz_specs:
        value, point, note = business_point(spec)
        name = spec.get("question") or spec.get("name", "?")
        result.business.append(FactorScore(name, "business", value, float(spec["weight"]), point, note))
    return result


# ---------------------------------------------------------------- history


def read_history(path: str | Path) -> list[dict[str, str]]:
    if not os.path.exists(path):
        return []
    with open(path, newline="", encoding="utf-8") as fh:
        return list(csv.DictReader(fh))


def append_history(path: str | Path, result: SCIResult) -> list[dict[str, str]]:
    """Add (or replace, if the release is already there) one row in the history CSV."""
    rows = [r for r in read_history(path) if r.get("release") != result.release]
    rows.append(
        {
            "release": result.release,
            "date": result.date,
            "technical": f"{result.technical_total:.2f}",
            "business": f"{result.business_total:.2f}",
            "alpha": f"{result.alpha:g}",
            "sci": f"{result.sci:.2f}",
        }
    )
    with open(path, "w", newline="", encoding="utf-8") as fh:
        writer = csv.DictWriter(fh, fieldnames=HISTORY_FIELDS)
        writer.writeheader()
        writer.writerows(rows)
    return rows


def chart_history(rows: list[dict[str, str]], out_png: str | Path) -> None:  # pragma: no cover - optional
    try:
        import matplotlib

        matplotlib.use("Agg")
        import matplotlib.pyplot as plt
    except ImportError as exc:
        raise InputError("charts need matplotlib: pip install -e '.[chart]'") from exc
    labels = [r["release"] for r in rows]
    sci = [float(r["sci"]) for r in rows]
    tech = [float(r["technical"]) * 2 for r in rows]
    biz = [float(r["business"]) * 2 for r in rows]
    fig, ax = plt.subplots(figsize=(7, 4))
    ax.plot(labels, sci, marker="o", linewidth=2.5, color="#1f4e79", label="SCI")
    ax.plot(labels, tech, marker=".", linewidth=1, linestyle="--", color="#6b8fb3", label="Technical (scaled to 100)")
    ax.plot(labels, biz, marker=".", linewidth=1, linestyle=":", color="#b36b00", label="Business (scaled to 100)")
    ax.set_ylim(0, 100)
    ax.set_ylabel("Index (0-100)")
    ax.set_title("Software Confidence Index by release")
    ax.grid(axis="y", alpha=0.3)
    ax.legend(frameon=False)
    fig.tight_layout()
    fig.savefig(out_png, dpi=120)
    plt.close(fig)
