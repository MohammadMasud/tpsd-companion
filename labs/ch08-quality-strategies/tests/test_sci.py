import pytest

from qualitykit import sci
from qualitykit._io import InputError, load_structured

DD_BANDS = [[2, 5], [8, 4], [14, 3], [20, 2], [25, 1]]


def test_book_defect_density_example():
    # Book: under 2 defects per KLOC -> 5 points; between 20 and 25 -> 1 point.
    spec = {"name": "dd", "accepted_range": [0, 25], "bands": DD_BANDS, "weight": 10}
    assert sci.technical_point(spec | {"value": 1.5})[1] == 5
    assert sci.technical_point(spec | {"value": 22})[1] == 1
    assert sci.technical_point(spec | {"value": 10})[1] == 3


def test_outside_accepted_range_scores_zero():
    spec = {"name": "dd", "accepted_range": [0, 25], "bands": DD_BANDS, "value": 30, "weight": 10}
    assert sci.technical_point(spec)[1] == 0
    biz = {"question": "q", "responses": [1, 2, 1], "accepted_range": [2, 5], "weight": 10}
    assert sci.business_point(biz)[1] == 0


def test_linear_interpolation_between_worst_and_best():
    spec = {"name": "cov", "value": 70, "higher_is_better": True, "best": 90, "worst": 50, "weight": 10}
    assert sci.technical_point(spec)[1] == pytest.approx(3.0)  # halfway -> 1 + 4 * 0.5
    spec["value"] = 99
    assert sci.technical_point(spec)[1] == 5  # clipped
    lower = {"name": "smells", "value": 21, "best": 2, "worst": 40, "weight": 10}
    assert sci.technical_point(lower)[1] == pytest.approx(3.0)


def test_weights_must_sum_to_ten():
    doc = {
        "technical": [{"name": "a", "value": 1, "point": 5, "weight": 6}],
        "business": [{"question": "b", "responses": [5], "weight": 10}],
    }
    with pytest.raises(InputError, match="sum to 10"):
        sci.compute(doc)


def test_survey_responses_must_be_1_to_5():
    with pytest.raises(InputError):
        sci.business_point({"question": "q", "responses": [6], "weight": 10})


def test_sci_hand_calculation():
    doc = {
        "release": "x",
        "technical": [
            {"name": "a", "value": 1, "bands": DD_BANDS, "weight": 6},  # 5 points -> 30
            {"name": "b", "value": 70, "higher_is_better": True, "best": 90, "worst": 50, "weight": 4},  # 3 -> 12
        ],
        "business": [
            {"question": "c", "responses": [4, 4, 4], "weight": 5},  # 4 -> 20
            {"question": "d", "responses": [2, 3], "weight": 5},  # 2.5 -> 12.5
        ],
    }
    r = sci.compute(doc)
    assert r.technical_total == pytest.approx(42)
    assert r.business_total == pytest.approx(32.5)
    assert r.sci == pytest.approx(74.5)  # equal balance: T + B
    r = sci.compute(doc | {"alpha": 0.7})
    assert r.sci == pytest.approx(2 * (0.7 * 42 + 0.3 * 32.5))


def test_perfect_release_scores_100():
    doc = {
        "technical": [{"name": "a", "value": 0, "point": 5, "weight": 10}],
        "business": [{"question": "b", "responses": [5, 5], "weight": 10}],
    }
    assert sci.compute(doc).sci == pytest.approx(100)


def test_examples_load_and_history_replaces_same_release(examples, tmp_path):
    r10 = sci.compute(load_structured(examples / "sci_release_1.0.yaml"))
    r11 = sci.compute(load_structured(examples / "sci_release_1.1.json"))
    assert 0 < r10.sci < r11.sci <= 100
    hist = tmp_path / "h.csv"
    sci.append_history(hist, r10)
    sci.append_history(hist, r11)
    rows = sci.append_history(hist, r11)
    assert [r["release"] for r in rows] == ["1.0", "1.1"]
