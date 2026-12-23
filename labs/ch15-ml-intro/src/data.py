"""
Synthetic training data: "will this task be overdue?"

Each row is a task *at the moment it was created* (plus its first 24 hours of
activity). The label `overdue` says whether it was finished after its due
date (or not at all).

The hidden "true" rule is written out below, so you can check what the
models learn. Real data is never this clean. That's the point of
Exercise 4 (noise) and Exercise 5 (leakage).
"""
import numpy as np
import pandas as pd

FEATURES_NUMERIC = ["description_length", "days_until_due", "status_changes_24h",
                    "comments_24h", "assignee_open_tasks"]
FEATURES_CATEGORICAL = ["created_weekday", "priority"]
FEATURES = FEATURES_NUMERIC + FEATURES_CATEGORICAL
TARGET = "overdue"
WEEKDAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]
PRIORITIES = ["LOW", "MEDIUM", "HIGH"]


def generate(n=5000, seed=42, noise=1.0):
    """Return a DataFrame with FEATURES and TARGET. Deterministic for a given seed."""
    rng = np.random.default_rng(seed)
    df = pd.DataFrame({
        "description_length": rng.gamma(shape=1.5, scale=150, size=n).astype(int),
        "days_until_due": rng.integers(0, 31, size=n),
        "status_changes_24h": rng.poisson(0.8, size=n),
        "comments_24h": rng.poisson(1.0, size=n),
        "assignee_open_tasks": rng.poisson(8, size=n),
        "created_weekday": rng.choice(WEEKDAYS, size=n, p=[.18, .18, .17, .17, .16, .07, .07]),
        "priority": rng.choice(PRIORITIES, size=n, p=[.3, .5, .2]),
    })

    # ---- the hidden rule (log-odds of being overdue) ------------------------
    logit = (
        -1.0
        - 0.12 * df["days_until_due"]                       # more time, less risk...
        + 2.2 * (df["days_until_due"] <= 2)                 # ...and very tight deadlines are risky
        + 0.004 * np.minimum(df["description_length"], 800) # big, vague tasks slip
        + 0.18 * (df["assignee_open_tasks"] - 8)            # overloaded assignee
        - 0.35 * df["status_changes_24h"]                   # someone started it quickly
        + 0.9 * df["created_weekday"].isin(["Fri", "Sat", "Sun"])
        - 0.6 * (df["priority"] == "HIGH")
        + 0.3 * (df["priority"] == "LOW")
    )
    logit = logit + rng.normal(0, noise, size=n)            # things we can't observe
    prob = 1 / (1 + np.exp(-logit))
    df[TARGET] = (rng.random(n) < prob).astype(int)
    return df


if __name__ == "__main__":
    data = generate()
    print(data.head())
    print(f"\n{len(data)} rows, overdue rate = {data[TARGET].mean():.1%}")
