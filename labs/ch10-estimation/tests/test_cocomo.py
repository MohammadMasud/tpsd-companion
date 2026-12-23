import pytest

from estimate import cocomo
from estimate._io import InputError


def test_basic_organic_matches_published_coefficients():
    r = cocomo.basic(10, "organic")
    assert r.effort_pm == pytest.approx(2.4 * 10**1.05)
    assert r.effort_pm == pytest.approx(26.93, rel=1e-3)
    assert r.duration_months == pytest.approx(2.5 * r.effort_pm**0.38)
    assert r.staff == pytest.approx(r.effort_pm / r.duration_months)


@pytest.mark.parametrize("mode,a,b", [("semi-detached", 3.0, 1.12), ("embedded", 3.6, 1.20)])
def test_basic_other_modes(mode, a, b):
    assert cocomo.basic(32, mode).effort_pm == pytest.approx(a * 32**b)


def test_intermediate_eaf_is_product_of_multipliers():
    r = cocomo.intermediate(6, "organic", {"ACAP": "H", "PCAP": "H", "TOOL": "VH"})
    assert r.eaf == pytest.approx(0.86 * 0.86 * 0.83)
    assert r.effort_pm == pytest.approx(3.2 * 6**1.05 * r.eaf)


def test_intermediate_nominal_drivers_give_eaf_one():
    assert cocomo.intermediate(5, "embedded").eaf == 1.0
    assert cocomo.intermediate(5, "embedded").effort_pm == pytest.approx(2.8 * 5**1.20)


def test_undefined_rating_is_rejected():
    with pytest.raises(InputError):
        cocomo.multiplier("TIME", "L")  # TIME has no Low rating
    with pytest.raises(InputError):
        cocomo.basic(0)
