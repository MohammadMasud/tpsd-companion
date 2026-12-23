"""Command line interface: ``python -m scrumkit <command> ...``."""

from __future__ import annotations

import argparse
import sys

from scrumkit import core
from scrumkit._io import InputError, read_csv, text_table


def cmd_burndown(a: argparse.Namespace) -> int:
    b = core.burndown(read_csv(a.file), a.days)
    print(f"Sprint burn-down: {b.committed:g} points committed over {b.sprint_days} days\n")
    print(core.ascii_burndown(b, height=a.height))
    print()
    ideal_now = b.ideal(b.today)
    state = "behind" if b.gap > 0 else "ahead of" if b.gap < 0 else "on"
    print(f"Day {b.today}: {b.remaining[-1]:g} points left, ideal {ideal_now:g} -> {abs(b.gap):g} points {state} the ideal line.")
    finish = b.projected_finish_day
    if finish is None:
        print("No burn so far: nothing to project. Raise the blocker at the Daily Scrum.")
    elif b.remaining[-1] <= 0:
        print(f"Sprint backlog burned down by day {b.today}.")
    else:
        verdict = "within the sprint" if finish <= b.sprint_days + 1e-9 else "AFTER the sprint ends: course-correct now"
        print(f"At the current rate ({b.burn_rate:.1f} points/day) the work finishes on day {finish:.1f}, {verdict}.")
    for day, added in b.scope_increases:
        print(f"! Day {day}: remaining went UP by {added:g} points. Was the added work agreed with the Developers?")
    for start, end in b.flat_streaks:
        print(f"! Days {start}-{end}: no points burned. Stories not closed when their tasks finish, or a blocker?")
    if a.png:
        core.png_burndown(b, a.png)
        print(f"PNG written to {a.png}")
    return 0


def cmd_velocity(a: argparse.Namespace) -> int:
    v = core.velocity(read_csv(a.file), a.window)
    roll = v.rolling()
    rows = []
    for s, r in zip(v.sprints, roll):
        sd = v.say_do(s)
        rows.append([s.sprint, "" if s.committed is None else f"{s.committed:g}", f"{s.completed:g}",
                     "" if sd is None else f"{sd:.0%}", "" if r is None else f"{r:.1f}", "#" * round(s.completed)])
    print(text_table(["Sprint", "Committed", "Completed", "Say/do", f"Rolling avg ({v.window})", ""], rows))
    print(f"\nForecast capacity for the next sprint: {v.forecast:.1f} points "
          f"(range {min(v.recent):g}-{max(v.recent):g} over the last {v.window} sprints)")
    print(f"Stability: {v.stability} (coefficient of variation {v.cv:.0%})")
    if a.remaining:
        lo, hi = core.sprints_needed(a.remaining, max(v.recent)), core.sprints_needed(a.remaining, min(v.recent))
        print(f"{a.remaining:g} points left in the backlog -> {lo}-{hi} sprints "
              f"(likely {core.sprints_needed(a.remaining, v.forecast)}).")
    if a.png:
        core.png_velocity(v, a.png)
        print(f"PNG written to {a.png}")
    return 0


def cmd_plan(a: argparse.Namespace) -> int:
    stories = core.parse_backlog(read_csv(a.backlog))
    if a.capacity:
        capacity = a.capacity
        source = "given"
    elif a.velocity:
        v = core.velocity(read_csv(a.velocity), a.window)
        capacity = v.forecast
        source = f"rolling average of the last {v.window} sprints"
    else:
        raise InputError("give --capacity POINTS or --velocity FILE")
    if a.focus != 1.0:
        capacity *= a.focus
        source += f", x {a.focus:g} focus factor"
    p = core.plan_sprint(stories, capacity, fill=a.fill, split_over=a.split_over)

    print(f"Capacity: {capacity:.1f} points ({source}); mode: {'fill' if a.fill else 'strict priority order'}\n")
    rows = [[s.priority, s.id, s.title, f"{s.points:g}"] for s in p.selected]
    rows.append(["", "", "TOTAL", f"{p.planned_points:g}"])
    print("Sprint backlog")
    print(text_table(["Rank", "ID", "Story", "Points"], rows))
    if p.skipped_too_big:
        label = "Skipped (did not fit)" if a.fill else "Stopped at (did not fit)"
        print(f"\n{label}: " + ", ".join(f"{s.id} ({s.points:g})" for s in p.skipped_too_big))
    if p.not_ready:
        print("Not ready (fails the Definition of Ready, groom first): " + ", ".join(s.id for s in p.not_ready))
    if p.split_candidates:
        print("Consider splitting (too big for one sprint): " + ", ".join(f"{s.id} ({s.points:g})" for s in p.split_candidates))
    health = "healthy" if 2 <= p.ready_sprints else "too thin: schedule more grooming"
    print(f"\nBacklog health: {p.ready_points:g} ready points = {p.ready_sprints:.1f} sprints of ready work ({health}; book: 2-3 sprints).")
    print("Next: in sprint planning, break each selected story into tasks of 8 hours or less.")
    return 0


def cmd_tasks(a: argparse.Namespace) -> int:
    r = core.check_tasks(read_csv(a.file))
    for band, names in r.sizes.items():
        print(f"{band}: {len(names)}")
        if band.startswith("split"):
            for n in names:
                print(f"   - {n}")
    print(f"\nHours by story: " + ", ".join(f"{k} {v:g} h" for k, v in r.hours_by_story.items()))
    flag = "OK" if r.unplanned_ok else "OVER the 20% threshold: stories were not groomed enough, or planning was too shallow"
    print(f"Tasks added during the sprint: {r.unplanned_ratio:.0%} ({flag})")
    return 0 if (r.unplanned_ok and not r.sizes["split (> 8 h)"]) or not a.strict else 2


def build_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(prog="scrumkit", description="Scrum helpers for Chapters 5-6")
    sub = p.add_subparsers(dest="command", required=True)

    s = sub.add_parser("burndown", help="Burn-down chart from daily remaining points")
    s.add_argument("file", help="CSV: day,remaining (day 0 = committed points)")
    s.add_argument("--days", type=int, help="sprint length in working days (default: last day in the file)")
    s.add_argument("--height", type=int, default=12)
    s.add_argument("--png", help="also write a PNG (needs matplotlib)")
    s.set_defaults(func=cmd_burndown)

    s = sub.add_parser("velocity", help="Velocity, rolling average and stability")
    s.add_argument("file", help="CSV: sprint,committed,completed")
    s.add_argument("--window", type=int, default=3)
    s.add_argument("--remaining", type=float, help="backlog points left, to forecast sprints")
    s.add_argument("--png", help="also write a PNG (needs matplotlib)")
    s.set_defaults(func=cmd_velocity)

    s = sub.add_parser("plan", help="Pick ready stories that fit the capacity")
    s.add_argument("backlog", help="CSV: id,title,points,priority,ready[,status]")
    s.add_argument("--capacity", type=float)
    s.add_argument("--velocity", help="velocity CSV; capacity = rolling average")
    s.add_argument("--window", type=int, default=3)
    s.add_argument("--focus", type=float, default=1.0, help="multiply capacity, e.g. 0.8 for holidays")
    s.add_argument("--fill", action="store_true", help="skip stories that do not fit and keep filling")
    s.add_argument("--split-over", type=float, default=8, help="flag stories bigger than this")
    s.set_defaults(func=cmd_plan)

    s = sub.add_parser("tasks", help="Check task sizes and unplanned work")
    s.add_argument("file", help="CSV: story,task,hours,owner,added_during_sprint")
    s.add_argument("--strict", action="store_true", help="exit 2 if any task needs splitting or unplanned > 20%%")
    s.set_defaults(func=cmd_tasks)
    return p


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    try:
        return args.func(args)
    except (InputError, FileNotFoundError) as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1
