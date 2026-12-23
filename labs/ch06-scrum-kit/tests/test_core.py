import csv

import pytest

from scrumkit import core
from scrumkit._io import InputError, read_csv


def rows(pairs):
    return [{"day": str(d), "remaining": str(r)} for d, r in pairs]


def test_burndown_ideal_gap_and_projection():
    b = core.burndown(rows([(0, 20), (1, 18), (2, 14), (3, 14), (4, 12)]), sprint_days=10)
    assert b.ideal(0) == 20 and b.ideal(5) == 10 and b.ideal(10) == 0
    assert b.gap == pytest.approx(12 - 12)  # ideal on day 4 = 20 * 0.6 = 12
    assert b.burn_rate == pytest.approx(2)
    assert b.projected_finish_day == pytest.approx(10)


def test_burndown_detects_scope_increase_and_flat_days(lab):
    b = core.burndown(read_csv(lab / "examples" / "burndown_sprint6.csv"), sprint_days=10)
    assert b.committed == 21 and b.today == 8
    assert b.scope_increases == [(6, 2)]
    assert b.flat_streaks == [(2, 4)]
    assert b.gap == pytest.approx(8 - 21 * 0.2)


def test_burndown_validation():
    with pytest.raises(InputError):
        core.burndown(rows([(1, 10)]))
    with pytest.raises(InputError):
        core.burndown(rows([(0, 10), (5, 3)]), sprint_days=3)


def test_ascii_chart_has_both_lines():
    b = core.burndown(rows([(0, 10), (1, 9), (2, 5)]), sprint_days=4)
    art = core.ascii_burndown(b, height=5)
    assert "#" in art and "." in art and "day" in art


def test_velocity_rolling_average_and_stability(lab):
    v = core.velocity(read_csv(lab / "examples" / "velocity_history.csv"), window=3)
    assert v.completed == [18, 22, 20, 17, 23]
    assert v.rolling() == [None, None, 20, pytest.approx(59 / 3), 20]
    assert v.forecast == 20
    assert v.cv == pytest.approx(((0 + 9 + 9) / 3) ** 0.5 / 20)
    assert v.stability == "fairly stable"
    assert v.say_do(v.sprints[0]) == pytest.approx(18 / 20)


def test_plan_strict_priority(lab):
    stories = core.parse_backlog(read_csv(lab / "templates" / "product-backlog.csv"))
    assert len(stories) == 16
    p = core.plan_sprint(stories, capacity=20)
    assert [s.id for s in p.selected] == ["US-1", "US-2", "US-3", "US-4", "US-5"]
    assert p.planned_points == 19
    assert [s.id for s in p.skipped_too_big] == ["US-6"]
    assert [s.id for s in p.not_ready] == ["TS-4", "EP-1"]
    assert [s.id for s in p.split_candidates] == ["EP-1"]
    assert p.ready_points == 46


def test_plan_fill_mode_skips_and_continues():
    stories = [
        core.Story("A", "", 5, 1, True), core.Story("B", "", 8, 2, True),
        core.Story("C", "", 3, 3, True), core.Story("D", "", 2, 4, False),
    ]
    strict = core.plan_sprint(stories, 9)
    assert [s.id for s in strict.selected] == ["A"]
    fill = core.plan_sprint(stories, 9, fill=True)
    assert [s.id for s in fill.selected] == ["A", "C"]
    assert [s.id for s in fill.skipped_too_big] == ["B"]


def test_done_stories_are_ignored():
    stories = [core.Story("A", "", 5, 1, True, "done"), core.Story("B", "", 3, 2, True)]
    assert [s.id for s in core.plan_sprint(stories, 5).selected] == ["B"]


@pytest.mark.parametrize("hours,band", [(1, "desirable"), (4, "desirable"), (6, "ok"), (8, "ok"), (9, "split")])
def test_task_size_bands(hours, band):
    assert core.size_band(hours).startswith(band)


def test_task_report(lab):
    r = core.check_tasks(read_csv(lab / "examples" / "tasks_sprint6.csv"))
    assert r.sizes["split (> 8 h)"] == ["TS-1: Contract tests for 400/401/404 responses"]
    assert r.unplanned_ratio == pytest.approx(2 / 13)
    assert r.unplanned_ok


def test_backlog_csv_is_well_formed(lab):
    with open(lab / "templates" / "product-backlog.csv", newline="") as fh:
        data = list(csv.DictReader(fh))
    assert sorted(int(r["priority"]) for r in data) == list(range(1, len(data) + 1))
    assert all(r["points"] in {"1", "2", "3", "5", "8", "13", "21"} for r in data)
