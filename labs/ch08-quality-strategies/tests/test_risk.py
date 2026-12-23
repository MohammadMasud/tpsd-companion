import pytest

from qualitykit import risk
from qualitykit._io import InputError

WEIGHTS = {"impact": 2.0, "likelihood": 1.0}
ROWS = [
    {"feature": "X", "impact": "5", "likelihood": "1", "test_hours": "4"},  # 2*5 + 1 = 11
    {"feature": "Y", "impact": "1", "likelihood": "5", "test_hours": "1"},  # 2 + 5 = 7
    {"feature": "Z", "impact": "3", "likelihood": "3", "test_hours": "3"},  # 6 + 3 = 9
]


def ranked():
    return risk.rank(risk.score_features(ROWS, WEIGHTS))


def test_weighted_score_and_order():
    plan = ranked()
    assert [f.feature for f in plan.features] == ["X", "Z", "Y"]
    assert [f.score for f in plan.features] == [11, 9, 7]
    assert plan.total_risk == 27
    assert plan.features[0].share == pytest.approx(100 * 11 / 27)
    assert plan.features[-1].cumulative == pytest.approx(100)
    assert plan.features[1].cumulative_hours == 7


def test_pareto_line_takes_shortest_prefix_reaching_target():
    plan = risk.apply_pareto(ranked(), 70)
    assert [f.feature for f in plan.selected] == ["X", "Z"]  # 40.7% then 74.1%
    assert plan.covered_risk == pytest.approx(100 * 20 / 27)


def test_time_budget_goes_down_the_list_sequentially():
    # Book: start at the top and go down the list. Z (3 h) no longer fits after X (4 h),
    # so we stop there, even though Y (1 h) would still fit.
    plan = risk.apply_time_budget(ranked(), 5)
    assert [f.feature for f in plan.selected] == ["X"]
    assert plan.selected_hours == 4


def test_rating_outside_scale_is_rejected():
    with pytest.raises(InputError):
        risk.score_features([{"feature": "Bad", "impact": "9", "likelihood": "1"}], WEIGHTS)


def test_missing_dimension_is_rejected():
    with pytest.raises(InputError):
        risk.score_features([{"feature": "Bad", "impact": "3"}], WEIGHTS)


def test_weights_parse():
    assert risk.parse_weights([{"dimension": "a", "weight": "3"}]) == {"a": 3.0}
    with pytest.raises(InputError):
        risk.parse_weights([{"dimension": "a", "weight": "0"}])
