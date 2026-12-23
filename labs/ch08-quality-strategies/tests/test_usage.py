import pytest

from qualitykit import usage


def test_quantile_matches_linear_interpolation():
    assert usage.quantile([1, 2, 3, 4, 5], 0.75) == 4
    assert usage.quantile([1, 2, 3, 4], 0.75) == pytest.approx(3.25)
    assert usage.quantile([7], 0.5) == 7


def test_third_quartile_line_on_mean_ranks():
    data = {"A": [1, 1], "B": [2, 3], "C": [3, 2], "D": [4, 5], "E": [5, 4]}
    # mean ranks sorted: [1, 2.5, 2.5, 4.5, 4.5]; Q3 position = 4 * 0.75 = 3 -> 4.5,
    # so with ties at the top of the range every feature falls inside the bucket.
    p = usage.plan(data, q=0.75)
    assert len(p.thorough) == 5
    p = usage.plan(data, q=0.5)  # median 2.5
    assert [f.feature for f in p.thorough] == ["A", "B", "C"]
    assert [f.feature for f in p.smoke] == ["D", "E"]


def test_scores_higher_is_better():
    data = {"A": [5], "B": [4], "C": [3], "D": [2], "E": [1]}
    p = usage.plan(data, q=0.75, higher_is_better=True)  # line = 0.25 quantile of scores = 2
    assert [f.feature for f in p.thorough] == ["A", "B", "C", "D"]
    assert [f.feature for f in p.smoke] == ["E"]


def test_aggregate_groups_rows():
    rows = [{"respondent": "u1", "feature": "A", "rank": "1"}, {"respondent": "u2", "feature": "A", "rank": "3"}]
    assert usage.aggregate(rows) == {"A": [1.0, 3.0]}
