"""Command line interface: ``python -m qualitykit <command> ...``."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from qualitykit import impact, risk, sci, usage
from qualitykit._io import InputError, load_structured, markdown_table, read_csv, text_table


# ---------------------------------------------------------------- risk-rank


def cmd_risk_rank(args: argparse.Namespace) -> int:
    weights = risk.parse_weights(read_csv(args.weights))
    features = risk.score_features(read_csv(args.features), weights, scale=(args.scale_min, args.scale_max))
    plan = risk.rank(features)
    if args.hours is not None and args.pareto is not None:
        raise InputError("use either --hours or --pareto, not both")
    if args.hours is not None:
        risk.apply_time_budget(plan, args.hours)
    elif args.pareto is not None:
        risk.apply_pareto(plan, args.pareto)

    if args.format == "json":
        print(json.dumps(
            {
                "weights": weights,
                "cutoff": plan.cutoff_reason,
                "covered_risk_percent": round(plan.covered_risk, 2),
                "features": [
                    {
                        "rank": f.rank, "feature": f.feature, "score": f.score, "share": round(f.share, 2),
                        "cumulative": round(f.cumulative, 2), "hours": f.hours, "test": f.selected,
                    }
                    for f in plan.features
                ],
            },
            indent=2,
        ))
        return 0

    headers = ["#", "Feature", "Risk score", "Share %", "Cum. %", "Test h", "Cum. h", "Test?"]
    rows = []
    line_drawn = False
    for f in plan.features:
        if plan.cutoff_reason and not f.selected and not line_drawn:
            line_drawn = True
            rows.append(["--", f"---- cut-off: {plan.cutoff_reason} ----", "", "", "", "", "", ""])
        rows.append([
            f.rank, f.feature, f"{f.score:g}", f"{f.share:.1f}", f"{f.cumulative:.1f}",
            "" if f.hours is None else f"{f.hours:g}",
            "" if f.cumulative_hours is None else f"{f.cumulative_hours:g}",
            "yes" if f.selected else "no",
        ])
    table = markdown_table(headers, rows) if args.format == "md" else text_table(headers, rows)
    print(f"Risk dimensions and weights: {', '.join(f'{k}={v:g}' for k, v in weights.items())}")
    print(table)
    sel = plan.selected
    hours = plan.selected_hours
    print(
        f"\nSelected {len(sel)} of {len(plan.features)} features "
        f"({100 * len(sel) / len(plan.features):.0f}%), covering {plan.covered_risk:.1f}% of total risk"
        + (f" in {hours:g} test hours." if hours is not None else ".")
    )
    if plan.cutoff_reason:
        print(f'Release label suggestion: "QA certified with {plan.covered_risk:.0f}% risk coverage"')
    return 0


# ---------------------------------------------------------------- impact-matrix


def cmd_impact_matrix(args: argparse.Namespace) -> int:
    mapping = impact.parse_mapping(read_csv(args.mapping))
    if args.git_diff:
        changed = impact.git_changed_files(args.git_diff, repo=args.repo)
    elif args.changed == "-":
        changed = sys.stdin.read().splitlines()
    elif args.changed:
        changed = Path(args.changed).read_text(encoding="utf-8").splitlines()
    else:
        raise InputError("give --changed FILE, --changed - (stdin) or --git-diff REF")
    matrix = impact.build_matrix(mapping, changed)

    out = [f"## Change-Functionality Impact Matrix ({len(matrix.changes)} changes)", ""]
    out.append(matrix.to_markdown(only_impacted_columns=args.compact))
    out += ["", "## Functionalities to retest", ""]
    if matrix.impacted:
        out += [f"- [ ] {f}" for f in matrix.impacted]
    else:
        out.append("_None of the changes map to a known functionality._")
    not_hit = [f for f in matrix.functionalities if f not in matrix.impacted]
    if not_hit:
        out += ["", "Not impacted (regression run optional): " + ", ".join(not_hit)]
    if matrix.unmapped:
        out += ["", "## Changes with unknown impact", "",
                "These files match no mapping rule. Ask the developers which functionality they touch,",
                "then add a rule to the mapping file:", ""]
        out += [f"- `{c}`" for c in matrix.unmapped]
    text = "\n".join(out) + "\n"
    if args.output:
        Path(args.output).write_text(text, encoding="utf-8")
        print(f"Wrote {args.output}")
    else:
        print(text, end="")
    return 2 if (args.strict and matrix.unmapped) else 0


# ---------------------------------------------------------------- usage-plan


def cmd_usage_plan(args: argparse.Namespace) -> int:
    column = args.column or ("score" if args.higher_is_better else "rank")
    data = usage.aggregate(read_csv(args.survey), value_column=column)
    p = usage.plan(data, q=args.quantile, higher_is_better=args.higher_is_better)
    label = "mean score" if args.higher_is_better else "mean rank"
    rows = [[i, f.feature, f"{f.mean_value:.2f}", f.responses, f.bucket.upper()] for i, f in enumerate(p.features, 1)]
    headers = ["#", "Feature", label.capitalize(), "Responses", "Test depth"]
    print(markdown_table(headers, rows) if args.format == "md" else text_table(headers, rows))
    op = ">=" if args.higher_is_better else "<="
    print(f"\nLine drawn at the {args.quantile:g} quantile: {label} {op} {p.line:.2f} is THOROUGH.")
    print(f"Thorough: {len(p.thorough)} features; smoke only: {len(p.smoke)} features.")
    return 0


# ---------------------------------------------------------------- sci


def _num(v: float) -> str:
    return f"{v:.2f}".rstrip("0").rstrip(".")


def _print_sci(result: sci.SCIResult) -> None:
    print(f"Software Confidence Index - release {result.release or '?'} {result.date}".rstrip())
    for kind, factors, total in (
        ("Technical factors", result.technical, result.technical_total),
        ("Business factors (end-user survey)", result.business, result.business_total),
    ):
        print(f"\n{kind}")
        rows = [[f.name, _num(f.value), f"{f.point:.2f}", f"{f.weight:g}", f"{f.contribution:.2f}", f.note] for f in factors]
        rows.append(["TOTAL", "", "", f"{sum(f.weight for f in factors):g}", f"{total:.2f} / 50", ""])
        print(text_table(["Factor", "Value", "Point (0-5)", "Weight", "Weighted", "Note"], rows))
    print(f"\nBalance: technical {result.alpha:.0%} / business {1 - result.alpha:.0%}")
    print(f"SCI = 2 x ({result.alpha:g} x {result.technical_total:.2f} + {1 - result.alpha:g} x {result.business_total:.2f})"
          f" = {result.sci:.1f}  (formula reconstructed - verify against the book)")


def cmd_sci(args: argparse.Namespace) -> int:
    if not args.file and not args.history:
        raise InputError("give an SCI file, or --history to show the trend")
    rows = sci.read_history(args.history) if args.history else []
    if args.file:
        result = sci.compute(load_structured(args.file))
        if args.format == "json":
            print(json.dumps({
                "release": result.release, "date": result.date, "alpha": result.alpha,
                "technical_total": round(result.technical_total, 2), "business_total": round(result.business_total, 2),
                "sci": round(result.sci, 2),
                "factors": [f.__dict__ | {"contribution": f.contribution} for f in result.technical + result.business],
            }, indent=2))
        else:
            _print_sci(result)
        if args.history:
            rows = sci.append_history(args.history, result)
            print(f"\nSaved release {result.release!r} to {args.history}")
    if args.history and rows and args.format != "json":
        print("\nTrend")
        prev = None
        table = []
        for r in rows:
            val = float(r["sci"])
            delta = "" if prev is None else f"{val - prev:+.1f}"
            table.append([r["release"], r["date"], r["sci"], delta, "#" * round(val / 2)])
            prev = val
        print(text_table(["Release", "Date", "SCI", "Change", "0" + " " * 23 + "50" + " " * 23 + "100"], table))
    if args.chart:
        if not rows:
            raise InputError("--chart needs --history with at least one release")
        sci.chart_history(rows, args.chart)
        print(f"Chart written to {args.chart}")
    return 0


# ---------------------------------------------------------------- parser


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(prog="qualitykit", description="Chapter 8 testing-strategy tools")
    sub = p.add_subparsers(dest="command", required=True)

    r = sub.add_parser("risk-rank", help="Risk-Weighted Testing: rank features by weighted risk")
    r.add_argument("features", help="CSV: feature,<dimension columns...>[,test_hours]")
    r.add_argument("--weights", required=True, help="CSV: dimension,weight")
    r.add_argument("--hours", type=float, help="time budget: take features in rank order until it runs out")
    r.add_argument("--pareto", type=float, metavar="PCT", help="draw the line where PCT%% of total risk is covered")
    r.add_argument("--scale-min", type=float, default=1)
    r.add_argument("--scale-max", type=float, default=5)
    r.add_argument("--format", choices=["text", "md", "json"], default="text")
    r.set_defaults(func=cmd_risk_rank)

    m = sub.add_parser("impact-matrix", help="Change Oriented Testing: Change-Functionality Impact Matrix")
    m.add_argument("mapping", help="CSV: path_pattern,functionality")
    m.add_argument("--changed", help="file with one changed path per line, or - for stdin")
    m.add_argument("--git-diff", metavar="REF", help="use `git diff --name-only REF` as the change list")
    m.add_argument("--repo", help="repository directory for --git-diff (default: current directory)")
    m.add_argument("--compact", action="store_true", help="only show impacted functionality columns")
    m.add_argument("--strict", action="store_true", help="exit with code 2 if a change has unknown impact")
    m.add_argument("-o", "--output", help="write the markdown to this file (e.g. for the release note)")
    m.set_defaults(func=cmd_impact_matrix)

    u = sub.add_parser("usage-plan", help="Usage-Driven Testing: thorough vs smoke from survey rankings")
    u.add_argument("survey", help="CSV: respondent,feature,rank (rank 1 = most important)")
    u.add_argument("--quantile", type=float, default=0.75, help="where to draw the line (default 0.75, the third quartile)")
    u.add_argument("--higher-is-better", action="store_true", help="survey holds scores where higher = more used")
    u.add_argument("--column", help="name of the value column (default: rank, or score with --higher-is-better)")
    u.add_argument("--format", choices=["text", "md"], default="text")
    u.set_defaults(func=cmd_usage_plan)

    s = sub.add_parser("sci", help="Software Confidence Index")
    s.add_argument("file", nargs="?", help="YAML or JSON with technical and business factors")
    s.add_argument("--history", help="CSV of past releases; this release is appended (or replaced)")
    s.add_argument("--chart", help="write a PNG trend chart (needs matplotlib)")
    s.add_argument("--format", choices=["text", "json"], default="text")
    s.set_defaults(func=cmd_sci)
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    try:
        return args.func(args)
    except (InputError, FileNotFoundError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1
