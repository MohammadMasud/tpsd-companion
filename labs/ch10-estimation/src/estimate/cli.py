"""Command line interface: ``python -m estimate <command> ...``."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from estimate import agile, choose, cocomo, compare, fpa, triangulate, ucp
from estimate._io import InputError, load_structured, read_csv, text_table


def _drivers(pairs: list[str] | None, file: str | None) -> dict[str, str]:
    drivers: dict[str, str] = {}
    if file:
        doc = load_structured(file)
        drivers.update(doc.get("drivers", doc))
    for p in pairs or []:
        if "=" not in p:
            raise InputError(f"--driver expects NAME=RATING, got {p!r}")
        k, v = p.split("=", 1)
        drivers[k.strip()] = v.strip()
    return drivers


# ------------------------------------------------------------------ cocomo


def cmd_cocomo(a: argparse.Namespace) -> int:
    kloc = a.kloc if a.kloc is not None else (a.sloc / 1000 if a.sloc else None)
    drivers: dict[str, str] = {}
    mode, model = a.mode, a.model
    if a.file:
        doc = load_structured(a.file)
        kloc = doc.get("kloc", kloc)
        mode = doc.get("mode", mode)
        model = doc.get("model", model)
        drivers = doc.get("drivers", {})
    if kloc is None:
        raise InputError("give --kloc, --sloc or a JSON file with 'kloc'")
    drivers.update(_drivers(a.driver, None))
    if drivers and model == "basic":
        model = "intermediate"
    r = cocomo.intermediate(float(kloc), mode, drivers) if model == "intermediate" else cocomo.basic(float(kloc), mode)
    print(f"COCOMO 81 {r.model}, {r.mode} mode, {r.kloc:g} KLOC")
    if r.multipliers:
        rows = [[k, cocomo.COST_DRIVERS[k][0], drivers.get(k, drivers.get(k.lower(), "")).upper(), f"{v:.2f}"]
                for k, v in r.multipliers.items()]
        print(text_table(["Driver", "Meaning", "Rating", "Multiplier"], rows))
        print(f"EAF (product of multipliers) = {r.eaf:.3f}")
    print(f"Effort   = {r.effort_pm:.1f} person-months")
    print(f"Schedule = {r.duration_months:.1f} months")
    print(f"Staff    = {r.staff:.1f} people on average")
    if a.hours_per_pm:
        print(f"Hours    = {r.effort_pm * a.hours_per_pm:,.0f} (at {a.hours_per_pm:g} h per person-month)")
    print("Remember (book): LOC-based models inherit every weakness of guessing SLOC up front.")
    return 0


# --------------------------------------------------------------------- fpa


def cmd_fpa(a: argparse.Namespace) -> int:
    r = fpa.compute(load_structured(a.file), a.hours_per_fp)
    rows = []
    for t, (lo, av, hi) in fpa.WEIGHTS.items():
        c = r.counts.get(t, {})
        sub = c.get("low", 0) * lo + c.get("average", 0) * av + c.get("high", 0) * hi
        rows.append([f"{t} {fpa.TYPE_NAMES[t]}", f"{c.get('low', 0)} x {lo}", f"{c.get('average', 0)} x {av}",
                     f"{c.get('high', 0)} x {hi}", sub])
    rows.append(["Unadjusted function points (UFP)", "", "", "", r.ufp])
    print(text_table(["Type", "Low", "Average", "High", "Points"], rows))
    print(f"\nSum of the 14 GSC ratings = {r.gsc_total}")
    print(f"VAF = 0.65 + 0.01 x {r.gsc_total} = {r.vaf:.2f}   (reconstructed standard IFPUG form - verify against the book)")
    print(f"FP  = {r.ufp} x {r.vaf:.2f} = {r.fp:.1f}")
    if r.hours is not None:
        print(f"Effort = {r.fp:.1f} FP x {r.hours_per_fp:g} h/FP = {r.hours:,.0f} hours")
    return 0


# --------------------------------------------------------------------- ucp


def cmd_ucp(a: argparse.Namespace) -> int:
    r = ucp.compute(load_structured(a.file), a.hours_per_ucp)
    lines = [
        ("UAW  (unadjusted actor weight)", f"{r.uaw:g}"),
        ("UUCW (unadjusted use case weight)", f"{r.uucw:g}"),
        ("UUCP = UAW + UUCW", f"{r.uucp:g}"),
        (f"TCF  = 0.6 + 0.01 x {r.tfactor:g}", f"{r.tcf:.3f}"),
        (f"EF   = 1.4 - 0.03 x {r.efactor:g}", f"{r.ef:.3f}"),
        ("UCP  = UUCP x TCF x EF", f"{r.ucp:.1f}"),
    ]
    width = max(len(label) for label, _ in lines)
    for label, value in lines:
        print(f"{label.ljust(width)} = {value}")
    print(f"Effort = {r.ucp:.1f} UCP x {r.hours_per_ucp:g} h/UCP = {r.hours:,.0f} hours")
    return 0


# ---------------------------------------------------------------- velocity


def cmd_velocity(a: argparse.Namespace) -> int:
    rows = read_csv(a.file)
    col = a.column
    velocities = [float(r[col]) for r in rows if r.get(col)]
    f = agile.velocity_forecast(velocities, a.remaining, a.last)
    print(f"Past velocities used: {', '.join(f'{v:g}' for v in f.velocities)}")
    print(f"Remaining backlog: {f.remaining_points:g} points\n")
    table = [
        ["Best case (max velocity)", f"{f.high:g}", f.best_case],
        ["Likely (average velocity)", f"{f.average:.1f}", f.likely],
        ["Worst case (min velocity)", f"{f.low:g}", f.worst_case],
    ]
    if a.sprint_weeks:
        for row in table:
            row.append(f"{row[2] * a.sprint_weeks:g}")
        print(text_table(["Scenario", "Velocity", "Sprints left", "Weeks"], table))
    else:
        print(text_table(["Scenario", "Velocity", "Sprints left"], table))
    print(f"\nPresent it as a range: {f.best_case}-{f.worst_case} sprints, most likely {f.likely}.")
    return 0


# -------------------------------------------------------------------- cone


def cmd_cone(a: argparse.Namespace) -> int:
    rows = agile.cone(a.estimate, a.phase)
    unit = a.unit
    print(f"Cone of uncertainty for a point estimate of {a.estimate:g} {unit}")
    print(text_table(["Phase", "Low", "High", "Range to present"],
                     [[label, f"{lo:,.0f}", f"{hi:,.0f}", f"{lo:,.0f}-{hi:,.0f} {unit}"] for _, label, lo, hi in rows]))
    print("\nMultipliers from McConnell (2006). The cone is the best case for skilled estimators;"
          "\nyou can do worse, you cannot do better - only luckier.")
    if a.chart:
        _cone_chart(a.estimate, unit, a.chart)
        print(f"Chart written to {a.chart}")
    return 0


def _cone_chart(estimate: float, unit: str, out: str) -> None:  # pragma: no cover - optional
    try:
        import matplotlib

        matplotlib.use("Agg")
        import matplotlib.pyplot as plt
    except ImportError as exc:
        raise InputError("charts need matplotlib: pip install -e '.[chart]'") from exc
    rows = agile.cone(estimate)
    xs = range(len(rows))
    lows = [r[2] for r in rows]
    highs = [r[3] for r in rows]
    fig, ax = plt.subplots(figsize=(8, 4.5))
    ax.fill_between(xs, lows, highs, color="#9ecae1", alpha=0.5, label="Likely range")
    ax.plot(xs, highs, color="#3182bd", linewidth=1.5)
    ax.plot(xs, lows, color="#3182bd", linewidth=1.5)
    ax.axhline(estimate, color="#444", linestyle="--", linewidth=1, label=f"Point estimate ({estimate:g} {unit})")
    ax.set_xticks(list(xs))
    ax.set_xticklabels([r[1].replace(" complete", "\ncomplete").replace(" definition", "\ndefinition") for r in rows], fontsize=8)
    ax.set_ylim(0, max(highs) * 1.05)
    ax.set_ylabel(unit)
    ax.set_title("Cone of uncertainty")
    ax.legend(frameon=False, loc="upper right")
    fig.tight_layout()
    fig.savefig(out, dpi=120)
    plt.close(fig)


# ------------------------------------------------------------------ delphi


def cmd_delphi(a: argparse.Namespace) -> int:
    d = agile.delphi(read_csv(a.file), a.threshold)
    rows = []
    prev = None
    for r in d.rounds:
        trend = "" if prev is None else ("narrower" if r.cv < prev.cv else "wider")
        rows.append([r.number, len(r.values), f"{min(r.values):g}", f"{r.median:g}", f"{max(r.values):g}",
                     f"{r.spread:.0%}", f"{r.cv:.0%}", trend, ", ".join(r.outliers()) or "-"])
        prev = r
    print(text_table(["Round", "Experts", "Min", "Median", "Max", "Spread", "CV", "vs prev", "Ask to explain (>25% off)"], rows))
    f = d.final
    status = "CONVERGED" if d.converged else "NOT converged: run another round"
    print(f"\n{status} (final CV {f.cv:.0%}, threshold {d.threshold:.0%}).")
    print(f"Estimate: median {f.median:g} {a.unit}, range {min(f.values):g}-{max(f.values):g} {a.unit}.")
    return 0


# -------------------------------------------------------------- bottom-up


def cmd_bottomup(a: argparse.Namespace) -> int:
    b = agile.bottom_up(read_csv(a.file))
    rows = [[n, f"{lo:g}", f"{hi:g}", f"{(lo + hi) / 2:g}"] for n, lo, hi in b.items]
    rows.append(["TOTAL", f"{b.best:g}", f"{b.worst:g}", f"{b.target:g}"])
    print(text_table(["Item", "Best", "Worst", "Target"], rows))
    print(f"\nPresent: {b.target:g} {a.unit} +/- {(b.worst - b.best) / 2:g} (best {b.best:g}, worst {b.worst:g}).")
    return 0


# ------------------------------------------------------------- triangulate


def cmd_triangulate(a: argparse.Namespace) -> int:
    if a.interactive:
        verdicts = [triangulate.judge(triangulate.interview())]
    elif a.file:
        verdicts = triangulate.judge_all(load_structured(a.file))
    else:
        raise InputError("give a requirements file or --interactive")
    if a.format == "json":
        print(json.dumps([v.__dict__ for v in verdicts], indent=2))
        return 0
    for v in verdicts:
        print(f"{v.id}: {v.text}")
        print(f"  => {v.decision.upper()}   (objective {v.legs['objective']}, MVP {v.legs['mvp']}, TCO {v.legs['tco']})")
        for reason in v.reasons:
            print(f"     - {reason}")
        print()
    summary = {d: sum(1 for v in verdicts if v.decision == d) for d in ("accept", "challenge", "reject")}
    print("Summary: " + ", ".join(f"{k} {n}" for k, n in summary.items()))
    return 0


# ------------------------------------------------------------------ choose


def cmd_choose(a: argparse.Namespace) -> int:
    advice = choose.choose(a.technology, a.methodology, a.domain, a.use_cases, a.history, not a.no_experts)
    rows = [[choose.NAMES[x.model], "yes" if x.suitable else "no", "; ".join(x.reasons)] for x in advice]
    print(text_table(["Model", "Candidate", "Why"], rows))
    picks = [choose.NAMES[x.model] for x in advice if x.suitable]
    print("\nCandidates: " + (", ".join(picks) or "none - revisit your assumptions"))
    print("Book: use at least two or three methods; if they land within 10-20% of each other, go ahead.")
    print("(Selection rules reconstructed from the book's prose; the original matrix is a figure.)")
    return 0


# ----------------------------------------------------------------- compare


def cmd_compare(a: argparse.Namespace) -> int:
    c = compare.run(a.config)
    print(f"Estimates for {c.project}\n")
    rows = [[r.method, f"{r.hours:,.0f}", f"{c.deviation(r):+.0%}", r.size, "; ".join(r.assumptions)] for r in c.results]
    print(text_table(["Method", "Hours", "vs median", "Size", "Assumptions"], rows))
    print(f"\nMedian {c.median:,.0f} h; spread between highest and lowest: {c.spread:.0%}")
    print(f"Verdict: {c.verdict}")
    agree = c.agreeing
    print(f"Within 20% of the median: {', '.join(r.method for r in agree)}")
    if c.phase:
        [(_, label, lo, hi)] = agile.cone(c.median, c.phase)
        print(f"\nPhase '{label}': present {lo:,.0f}-{hi:,.0f} hours (cone of uncertainty around the median).")
    return 0


# ------------------------------------------------------------------ parser


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(prog="estimate", description="Chapter 10 estimation calculators")
    sub = p.add_subparsers(dest="command", required=True)

    s = sub.add_parser("cocomo", help="COCOMO 81 basic or intermediate")
    s.add_argument("file", nargs="?", help="optional JSON with kloc, mode, model and drivers")
    s.add_argument("--kloc", type=float)
    s.add_argument("--sloc", type=float)
    s.add_argument("--mode", choices=cocomo.MODES, default="organic")
    s.add_argument("--model", choices=["basic", "intermediate"], default="basic")
    s.add_argument("--driver", action="append", metavar="NAME=RATING", help="e.g. --driver RELY=H (implies intermediate)")
    s.add_argument("--hours-per-pm", type=float, help="convert person-months to hours (e.g. 152)")
    s.set_defaults(func=cmd_cocomo)

    s = sub.add_parser("fpa", help="Function Point Analysis")
    s.add_argument("file", help="JSON/YAML with 'functions' or 'counts', and 'gsc'")
    s.add_argument("--hours-per-fp", type=float)
    s.set_defaults(func=cmd_fpa)

    s = sub.add_parser("ucp", help="Use Case Points")
    s.add_argument("file", help="JSON/YAML with actors, use_cases, technical_factors, environment_factors")
    s.add_argument("--hours-per-ucp", type=float, help="default 20 (Karner)")
    s.set_defaults(func=cmd_ucp)

    s = sub.add_parser("velocity", help="Forecast sprints left from past velocities")
    s.add_argument("file", help="CSV with a 'points' column (one row per past sprint)")
    s.add_argument("--remaining", type=float, required=True, help="story points left in the backlog")
    s.add_argument("--column", default="points")
    s.add_argument("--last", type=int, help="only use the last N sprints")
    s.add_argument("--sprint-weeks", type=float)
    s.set_defaults(func=cmd_velocity)

    s = sub.add_parser("cone", help="Cone of uncertainty ranges for a point estimate")
    s.add_argument("--estimate", type=float, required=True)
    s.add_argument("--phase", choices=[c[0] for c in agile.CONE_PHASES])
    s.add_argument("--unit", default="hours")
    s.add_argument("--chart", help="write a PNG (needs matplotlib)")
    s.set_defaults(func=cmd_cone)

    s = sub.add_parser("delphi", help="Aggregate Delphi rounds")
    s.add_argument("file", help="CSV: round,expert,estimate")
    s.add_argument("--threshold", type=float, default=0.15, help="converged when CV <= this (default 0.15)")
    s.add_argument("--unit", default="hours")
    s.set_defaults(func=cmd_delphi)

    s = sub.add_parser("bottomup", help="Bottom-up heuristic with best and worst cases")
    s.add_argument("file", help="CSV: item,best,worst")
    s.add_argument("--unit", default="hours")
    s.set_defaults(func=cmd_bottomup)

    s = sub.add_parser("triangulate", help="Check requirements against objective, MVP and TCO")
    s.add_argument("file", nargs="?")
    s.add_argument("--interactive", action="store_true")
    s.add_argument("--format", choices=["text", "json"], default="text")
    s.set_defaults(func=cmd_triangulate)

    s = sub.add_parser("choose", help="Suggest estimation models for a context")
    s.add_argument("--technology", choices=["oop", "procedural"], default="oop")
    s.add_argument("--methodology", choices=["agile", "iterative", "waterfall"], default="agile")
    s.add_argument("--domain", choices=["mis", "embedded", "systems"], default="mis")
    s.add_argument("--use-cases", action="store_true", help="the use cases are already written")
    s.add_argument("--history", action="store_true", help="you have historical data from similar projects")
    s.add_argument("--no-experts", action="store_true", help="no experts available for Delphi")
    s.set_defaults(func=cmd_choose)

    s = sub.add_parser("compare", help="Run several methods from a config file and compare")
    s.add_argument("config")
    s.set_defaults(func=cmd_compare)
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    try:
        return args.func(args)
    except (InputError, FileNotFoundError, KeyError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1
