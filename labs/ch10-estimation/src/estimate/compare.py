"""Run several estimation methods on one project and compare them.

Book, "Choose the right Estimation Model" and best practice 10: try two or three
methods; if they agree within 10-20 % you can go with any of them, but a large
gap means more unknowns and calls for care before committing.

The config file (JSON) names an input file per method plus the assumptions that
turn each method's size into hours. Paths are relative to the config file.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
from statistics import median
from typing import Any

from estimate import agile, cocomo, fpa, ucp
from estimate._io import InputError, load_structured, read_csv, to_float


@dataclass
class MethodResult:
    method: str
    hours: float
    size: str
    assumptions: list[str] = field(default_factory=list)


@dataclass
class Comparison:
    project: str
    results: list[MethodResult]
    phase: str | None = None

    @property
    def median(self) -> float:
        return median(r.hours for r in self.results)

    @property
    def spread(self) -> float:
        """(max - min) / min: how far apart the most and least expensive estimates are."""
        hs = [r.hours for r in self.results]
        return (max(hs) - min(hs)) / min(hs)

    def deviation(self, r: MethodResult) -> float:
        return (r.hours - self.median) / self.median

    @property
    def verdict(self) -> str:
        if self.spread <= 0.10:
            return "close agreement (within 10%): pick any of them"
        if self.spread <= 0.20:
            return "acceptable agreement (within 20%): pick any, state the range"
        return "LARGE GAP: many unknowns, be careful before committing; resolve the outliers first"

    @property
    def agreeing(self) -> list[MethodResult]:
        return [r for r in self.results if abs(self.deviation(r)) <= 0.20]


def run(config_path: str | Path) -> Comparison:
    config_path = Path(config_path)
    cfg = load_structured(config_path)
    base = config_path.parent
    methods: dict[str, Any] = cfg.get("methods") or {}
    hpm = to_float(cfg.get("hours_per_person_month", 152), "hours_per_person_month")
    results: list[MethodResult] = []

    for name, spec in methods.items():
        path = base / spec["file"]
        if name == "cocomo":
            doc = load_structured(path)
            if doc.get("model", "basic") == "intermediate":
                r = cocomo.intermediate(doc["kloc"], doc.get("mode", "organic"), doc.get("drivers"))
            else:
                r = cocomo.basic(doc["kloc"], doc.get("mode", "organic"))
            results.append(MethodResult("COCOMO " + r.model, r.effort_pm * hpm,
                                        f"{r.kloc:g} KLOC, {r.effort_pm:.1f} PM, EAF {r.eaf:.2f}",
                                        [f"{hpm:g} hours per person-month", f"mode {r.mode}"]))
        elif name == "fpa":
            r = fpa.compute(load_structured(path), spec.get("hours_per_fp"))
            if r.hours is None:
                raise InputError("compare: fpa needs hours_per_fp")
            results.append(MethodResult("Function points", r.hours, f"{r.ufp} UFP x VAF {r.vaf:.2f} = {r.fp:.1f} FP",
                                        [f"{r.hours_per_fp:g} hours per FP"]))
        elif name == "ucp":
            r = ucp.compute(load_structured(path), spec.get("hours_per_ucp"))
            results.append(MethodResult("Use case points", r.hours, f"{r.ucp:.1f} UCP",
                                        [f"{r.hours_per_ucp:g} hours per UCP"]))
        elif name == "story-points":
            velocities = [to_float(row["points"], "velocity") for row in read_csv(path)]
            fc = agile.velocity_forecast(velocities, to_float(spec["backlog_points"], "backlog_points"), spec.get("last"))
            per_sprint = to_float(spec["team_hours_per_sprint"], "team_hours_per_sprint")
            results.append(MethodResult("Story points + velocity", fc.likely * per_sprint,
                                        f"{fc.remaining_points:g} pts / {fc.average:.1f} per sprint = {fc.likely} sprints "
                                        f"(range {fc.best_case}-{fc.worst_case})",
                                        [f"{per_sprint:g} team hours per sprint"]))
        elif name == "delphi":
            d = agile.delphi(read_csv(path))
            results.append(MethodResult("Delphi", d.final.median,
                                        f"round {d.final.number} median, CV {d.final.cv:.0%}",
                                        ["experts estimated hours directly"]))
        elif name == "bottom-up":
            b = agile.bottom_up(read_csv(path))
            results.append(MethodResult("Bottom-up heuristic", b.target,
                                        f"{len(b.items)} items, best {b.best:g} h / worst {b.worst:g} h",
                                        ["target = (best + worst) / 2"]))
        else:
            raise InputError(f"compare: unknown method {name!r}")
    if len(results) < 2:
        raise InputError("compare needs at least two methods")
    return Comparison(str(cfg.get("project", config_path.stem)), results, cfg.get("phase"))
