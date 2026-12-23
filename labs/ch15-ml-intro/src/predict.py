"""
Load the saved model and score one task. This is the function you will wrap in
an HTTP endpoint in Exercise 6.

    python src/predict.py '{"description_length": 900, "days_until_due": 1,
                            "status_changes_24h": 0, "comments_24h": 0,
                            "assignee_open_tasks": 15, "created_weekday": "Fri",
                            "priority": "LOW"}'
"""
import json
import os
import sys

import joblib
import pandas as pd

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from data import FEATURES, PRIORITIES, WEEKDAYS  # noqa: E402
from train import MODEL_PATH  # noqa: E402


class InvalidTask(ValueError):
    pass


def validate(task):
    """Reject bad input before it reaches the model (the same lesson as Lab 12)."""
    missing = [f for f in FEATURES if f not in task]
    if missing:
        raise InvalidTask(f"missing fields: {missing}")
    for f in ("description_length", "days_until_due", "status_changes_24h", "comments_24h",
              "assignee_open_tasks"):
        if not isinstance(task[f], int) or isinstance(task[f], bool) or task[f] < 0:
            raise InvalidTask(f"{f} must be a non-negative integer")
    if task["created_weekday"] not in WEEKDAYS:
        raise InvalidTask(f"created_weekday must be one of {WEEKDAYS}")
    if task["priority"] not in PRIORITIES:
        raise InvalidTask(f"priority must be one of {PRIORITIES}")


def load(path=MODEL_PATH):
    if not os.path.exists(path):
        raise FileNotFoundError(f"{path} not found. Run: python src/train.py")
    return joblib.load(path)


def predict(task, bundle=None, threshold=0.5):
    validate(task)
    bundle = bundle or load()
    row = pd.DataFrame([{f: task[f] for f in bundle["features"]}])
    proba = float(bundle["model"].predict_proba(row)[0, 1])
    return {"overdue_probability": round(proba, 4), "overdue": proba >= threshold,
            "model": bundle["name"]}


if __name__ == "__main__":
    example = {"description_length": 900, "days_until_due": 1, "status_changes_24h": 0,
               "comments_24h": 0, "assignee_open_tasks": 15, "created_weekday": "Fri", "priority": "LOW"}
    print(json.dumps(predict(json.loads(sys.argv[1]) if len(sys.argv) > 1 else example), indent=2))
