import json

import pytest

from estimate import fpa
from estimate._io import InputError


def test_task_manager_hand_calculation(examples):
    doc = json.loads((examples / "task-manager" / "fpa.json").read_text())
    r = fpa.compute(doc)
    # EI: 3 average x 4 + 2 low x 3 = 18; EO: 1 average x 5 = 5;
    # EQ: 1 average x 4 + 2 low x 3 = 10; ILF: 2 low x 7 = 14  ->  UFP = 47
    assert r.ufp == 47
    assert r.gsc_total == 40
    assert r.vaf == pytest.approx(1.05)  # 0.65 + 0.01 * 40
    assert r.fp == pytest.approx(49.35)
    assert r.hours == pytest.approx(49.35 * 12)


def test_counts_form_and_vaf_bounds():
    counts = {"EI": {"high": 1}, "EIF": {"low": 2}}
    assert fpa.unadjusted(counts) == 6 + 2 * 5
    assert fpa.vaf([0] * 14)[1] == pytest.approx(0.65)
    assert fpa.vaf([5] * 14)[1] == pytest.approx(1.35)
    r = fpa.compute({"counts": counts, "gsc": [3] * 14}, hours_per_fp=10)
    assert r.fp == pytest.approx(16 * 1.07)
    assert r.hours == pytest.approx(16 * 1.07 * 10)


def test_gsc_validation():
    with pytest.raises(InputError):
        fpa.vaf([3] * 13)
    with pytest.raises(InputError):
        fpa.vaf([6] + [0] * 13)
    with pytest.raises(InputError):
        fpa.vaf({"Not a GSC": 1})
