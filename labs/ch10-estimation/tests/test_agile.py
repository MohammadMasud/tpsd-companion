import pytest

from estimate import agile
from estimate._io import InputError


def test_velocity_range():
    f = agile.velocity_forecast([18, 22, 20, 17, 23], 68)
    assert (f.low, f.average, f.high) == (17, 20, 23)
    assert (f.best_case, f.likely, f.worst_case) == (3, 4, 4)
    assert agile.velocity_forecast([10, 20, 30], 60, last=2).average == 25
    assert agile.velocity_forecast([20], 40).likely == 2  # exact division, no extra sprint


def test_velocity_needs_data():
    with pytest.raises(InputError):
        agile.velocity_forecast([], 10)


def test_cone_ranges():
    rows = agile.cone(1000)
    assert rows[0][2:] == (250, 4000)
    assert agile.cone(1000, "requirements") == [("requirements", "Requirements complete", 670, 1500)]
    assert rows[-1][2:] == (1000, 1000)
    with pytest.raises(InputError):
        agile.cone(1000, "nonsense")


def test_delphi_convergence():
    rows = [
        {"round": "1", "expert": "a", "estimate": "400"}, {"round": "1", "expert": "b", "estimate": "1200"},
        {"round": "2", "expert": "a", "estimate": "580"}, {"round": "2", "expert": "b", "estimate": "640"},
        {"round": "2", "expert": "c", "estimate": "600"}, {"round": "2", "expert": "d", "estimate": "680"},
    ]
    d = agile.delphi(rows)
    assert len(d.rounds) == 2
    assert d.rounds[0].cv > d.final.cv
    assert d.final.median == 620
    assert d.final.cv == pytest.approx(1475**0.5 / 625)
    assert d.converged
    assert d.rounds[0].outliers() == ["a", "b"]


def test_bottom_up_target_is_average_of_best_and_worst(examples):
    from estimate._io import read_csv

    b = agile.bottom_up(read_csv(examples / "task-manager" / "bottom_up.csv"))
    assert (b.best, b.worst, b.target) == (432, 740, 586)
    with pytest.raises(InputError):
        agile.bottom_up([{"item": "x", "best": "5", "worst": "2"}])
