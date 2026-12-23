"""
Quantum programs are probabilistic, so tests must be statistical.
We use a chi-square goodness-of-fit test against the expected distribution, with a
very small false-alarm rate (p = 0.001). That gives a fixed critical value, so
no SciPy is needed. Simulator seeds make the tests repeatable; remove the seeds
and they should still pass about 999 times in 1000.
"""
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "src"))

from circuits import (ORACLES, bell_state, deutsch, ghz, grover_2q, histogram,  # noqa: E402
                      probabilities, run, superposition)

SHOTS = 4000
# chi-square critical values at p = 0.001 for df = 1, 3, 7
CHI2_CRIT = {1: 10.828, 3: 16.266, 7: 24.322}


def chi_square(counts, expected_probs, shots):
    """Sum over outcomes of (observed - expected)^2 / expected."""
    stat = 0.0
    for outcome, p in expected_probs.items():
        expected = p * shots
        stat += (counts.get(outcome, 0) - expected) ** 2 / expected
    return stat


def assert_distribution(counts, expected_probs, shots=SHOTS):
    unexpected = set(counts) - set(expected_probs)
    assert not unexpected, f"impossible outcomes observed: {unexpected}"
    df = len(expected_probs) - 1
    stat = chi_square(counts, expected_probs, shots)
    assert stat < CHI2_CRIT[df], f"chi2={stat:.2f} >= {CHI2_CRIT[df]} for {counts}"


@pytest.mark.parametrize("seed", [1, 2, 3])
def test_hadamard_gives_fair_coin(seed):
    counts = run(superposition(1), shots=SHOTS, seed=seed)
    assert_distribution(counts, {"0": 0.5, "1": 0.5})


def test_three_qubit_superposition_is_uniform_over_8_outcomes():
    counts = run(superposition(3), shots=8000, seed=4)
    assert len(counts) == 8
    assert_distribution(counts, {format(i, "03b"): 1 / 8 for i in range(8)}, shots=8000)


def test_exact_superposition_probabilities():
    probs = probabilities(superposition(1))
    assert probs == pytest.approx({"0": 0.5, "1": 0.5})


@pytest.mark.parametrize("seed", [5, 6])
def test_bell_state_outcomes_always_agree(seed):
    counts = run(bell_state(), shots=SHOTS, seed=seed)
    assert set(counts) <= {"00", "11"}, "entangled qubits must never disagree"
    assert_distribution(counts, {"00": 0.5, "11": 0.5})


def test_bell_state_is_not_just_two_independent_coins():
    """Two independent fair coins would give 01 and 10 half the time."""
    counts = run(bell_state(), shots=SHOTS, seed=8)
    disagree = counts.get("01", 0) + counts.get("10", 0)
    assert disagree == 0


def test_ghz_three_qubits():
    counts = run(ghz(3), shots=SHOTS, seed=9)
    assert_distribution(counts, {"000": 0.5, "111": 0.5})


@pytest.mark.parametrize("kind", ORACLES)
def test_deutsch_decides_in_one_query(kind):
    counts = run(deutsch(kind), shots=500, seed=10)
    expected = "0" if kind.startswith("constant") else "1"
    assert counts == {expected: 500}


def test_deutsch_rejects_unknown_oracle():
    with pytest.raises(ValueError):
        deutsch("random")


@pytest.mark.parametrize("marked", ["00", "01", "10", "11"])
def test_grover_finds_marked_item_with_certainty(marked):
    assert probabilities(grover_2q(marked)) == pytest.approx({marked: 1.0}, abs=1e-9)
    assert run(grover_2q(marked), shots=500, seed=11) == {marked: 500}


def test_histogram_renders_percentages():
    text = histogram({"0": 30, "1": 10}, width=10)
    assert "75.0%" in text and "25.0%" in text
