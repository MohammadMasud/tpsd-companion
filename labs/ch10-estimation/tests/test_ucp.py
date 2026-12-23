import json

import pytest

from estimate import ucp
from estimate._io import InputError


def test_task_manager_hand_calculation(examples):
    doc = json.loads((examples / "task-manager" / "ucp.json").read_text())
    r = ucp.compute(doc)
    assert r.uaw == 3 + 3 + 1
    # transactions -> simple(<=3)=5, average(4-7)=10: 5+5+10+10+10+5+10+5
    assert r.uucw == 60
    assert r.uucp == 67
    # TF: 2*3 + 3 + 3 + 1 + 2 + 0.5*3 + 0.5*4 + 2*2 + 4 + 2 + 4 + 0 + 0 = 32.5
    assert r.tfactor == pytest.approx(32.5)
    assert r.tcf == pytest.approx(0.925)
    # EF: 1.5*3 + 0.5*2 + 4 + 0.5*3 + 4 + 2*4 - 0 - 1 = 22
    assert r.efactor == pytest.approx(22)
    assert r.ef == pytest.approx(0.74)
    assert r.ucp == pytest.approx(67 * 0.925 * 0.74)
    assert r.hours == pytest.approx(67 * 0.925 * 0.74 * 20)


def test_default_hours_per_ucp_is_20():
    doc = {
        "actors": [{"complexity": "simple"}],
        "use_cases": [{"complexity": "complex"}],
        "technical_factors": {f"T{i}": 0 for i in range(1, 14)},
        "environment_factors": {f"E{i}": 0 for i in range(1, 9)},
    }
    r = ucp.compute(doc)
    assert r.uucp == 16 and r.tcf == pytest.approx(0.6) and r.ef == pytest.approx(1.4)
    assert r.hours_per_ucp == 20
    assert r.hours == pytest.approx(16 * 0.6 * 1.4 * 20)


@pytest.mark.parametrize("tx,expected", [(1, "simple"), (3, "simple"), (4, "average"), (7, "average"), (8, "complex")])
def test_classify_use_case(tx, expected):
    assert ucp.classify_use_case(tx) == expected


def test_missing_factor_is_reported():
    with pytest.raises(InputError, match="T13"):
        ucp.compute({
            "actors": [{"complexity": "simple"}], "use_cases": [{"complexity": "simple"}],
            "technical_factors": {f"T{i}": 1 for i in range(1, 13)},
            "environment_factors": {f"E{i}": 1 for i in range(1, 9)},
        })
