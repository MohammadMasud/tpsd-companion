import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "src"))

from data import FEATURES, TARGET, generate  # noqa: E402
from predict import InvalidTask, predict  # noqa: E402
from train import compare, main  # noqa: E402

GOOD_TASK = {"description_length": 900, "days_until_due": 1, "status_changes_24h": 0, "comments_24h": 0,
             "assignee_open_tasks": 15, "created_weekday": "Fri", "priority": "LOW"}
SAFE_TASK = {"description_length": 40, "days_until_due": 25, "status_changes_24h": 3, "comments_24h": 2,
             "assignee_open_tasks": 3, "created_weekday": "Tue", "priority": "HIGH"}


@pytest.fixture(scope="module")
def results():
    table, fitted, holdout = compare(generate(4000, seed=7), seed=7)
    return table.astype(float), fitted, holdout


def test_data_is_deterministic_and_has_no_label_in_features():
    a, b = generate(500, seed=1), generate(500, seed=1)
    assert a.equals(b)
    assert TARGET not in FEATURES
    assert set(FEATURES) | {TARGET} == set(a.columns)


def test_label_is_imbalanced_but_not_degenerate():
    rate = generate(5000, seed=3)[TARGET].mean()
    assert 0.15 < rate < 0.5


def test_baseline_looks_accurate_but_finds_no_overdue_tasks(results):
    table, *_ = results
    base = table.loc["baseline (majority)"]
    assert base["accuracy"] > 0.5          # "accurate"...
    assert base["recall"] == 0             # ...but useless: it never flags a task


@pytest.mark.parametrize("name", ["logistic regression", "random forest"])
def test_real_models_beat_the_baseline(results, name):
    table, *_ = results
    model, base = table.loc[name], table.loc["baseline (majority)"]
    assert model["f1"] > base["f1"] + 0.3
    assert model["recall"] > 0.5
    assert model["roc_auc"] > 0.75


def test_confusion_matrix_adds_up(results):
    table, _, (X_test, y_test) = results
    for _, r in table.iterrows():
        assert r["tn"] + r["fp"] + r["fn"] + r["tp"] == len(y_test)
        assert r["tp"] + r["fn"] == y_test.sum()


def test_model_ranks_a_risky_task_above_a_safe_one(results, tmp_path):
    model_path = tmp_path / "m.joblib"
    main(["--rows", "3000", "--seed", "11", "--save", str(model_path)])
    import joblib
    bundle = joblib.load(model_path)
    risky, safe = predict(GOOD_TASK, bundle), predict(SAFE_TASK, bundle)
    assert 0.0 <= safe["overdue_probability"] < risky["overdue_probability"] <= 1.0
    assert risky["overdue"] is True and safe["overdue"] is False


@pytest.mark.parametrize("bad", [
    {k: v for k, v in GOOD_TASK.items() if k != "priority"},
    {**GOOD_TASK, "days_until_due": -3},
    {**GOOD_TASK, "days_until_due": "soon"},
    {**GOOD_TASK, "created_weekday": "Funday"},
])
def test_predict_rejects_invalid_input(bad):
    with pytest.raises(InvalidTask):
        predict(bad, bundle={"features": FEATURES, "model": None, "name": "x"})
