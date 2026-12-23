"""
Train and compare three models that predict whether a task will be overdue:

  1. Baseline (DummyClassifier): always predicts the majority class
  2. Logistic regression: a linear model, easy to explain
  3. Random forest: a non-linear ensemble of decision trees

Book: Chapter 15, "Machine Learning" (Tom Mitchell's definition: a program
learns from experience E, for task T, measured by performance P) and
"Machine Learning Algorithms" (classification, logistic regression, ...).
Here T = "predict overdue", E = historical tasks, P = precision/recall/F1.

    python src/train.py                # prints the comparison, saves models/overdue_model.joblib
    python src/train.py --rows 20000 --noise 2.0
"""
import argparse
import os
import sys

import joblib
import pandas as pd
from sklearn.compose import ColumnTransformer
from sklearn.dummy import DummyClassifier
from sklearn.ensemble import RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (accuracy_score, confusion_matrix, f1_score, precision_score,
                             recall_score, roc_auc_score)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import OneHotEncoder, StandardScaler

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from data import FEATURES, FEATURES_CATEGORICAL, FEATURES_NUMERIC, TARGET, generate  # noqa: E402

MODEL_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "models", "overdue_model.joblib")


def preprocessor(scale=True):
    return ColumnTransformer([
        ("num", StandardScaler() if scale else "passthrough", FEATURES_NUMERIC),
        ("cat", OneHotEncoder(handle_unknown="ignore"), FEATURES_CATEGORICAL),
    ])


def build_models(seed=42):
    """Every model is a Pipeline: preprocessing is fitted on TRAINING data only."""
    return {
        "baseline (majority)": Pipeline([("prep", preprocessor()),
                                         ("clf", DummyClassifier(strategy="most_frequent"))]),
        "logistic regression": Pipeline([("prep", preprocessor()),
                                         ("clf", LogisticRegression(max_iter=1000, class_weight="balanced"))]),
        "random forest": Pipeline([("prep", preprocessor(scale=False)),
                                   ("clf", RandomForestClassifier(n_estimators=200, min_samples_leaf=5,
                                                                  class_weight="balanced", random_state=seed,
                                                                  n_jobs=-1))]),
    }


def split(df, seed=42, test_size=0.25):
    # stratify keeps the overdue rate the same in train and test
    return train_test_split(df[FEATURES], df[TARGET], test_size=test_size,
                            random_state=seed, stratify=df[TARGET])


def evaluate(model, X_test, y_test, threshold=0.5):
    proba = model.predict_proba(X_test)[:, 1]
    pred = (proba >= threshold).astype(int)
    tn, fp, fn, tp = confusion_matrix(y_test, pred, labels=[0, 1]).ravel()
    return {
        "accuracy": accuracy_score(y_test, pred),
        "precision": precision_score(y_test, pred, zero_division=0),
        "recall": recall_score(y_test, pred, zero_division=0),
        "f1": f1_score(y_test, pred, zero_division=0),
        "roc_auc": roc_auc_score(y_test, proba) if len(set(proba)) > 1 else 0.5,
        "tn": int(tn), "fp": int(fp), "fn": int(fn), "tp": int(tp),
    }


def compare(df, seed=42):
    X_train, X_test, y_train, y_test = split(df, seed)
    results, fitted = {}, {}
    for name, model in build_models(seed).items():
        model.fit(X_train, y_train)
        results[name] = evaluate(model, X_test, y_test)
        fitted[name] = model
    return pd.DataFrame(results).T, fitted, (X_test, y_test)


def print_confusion(name, r):
    print(f"\n{name}: confusion matrix (rows = actual, columns = predicted)")
    print("                 pred on-time  pred overdue")
    print(f"actual on-time   {int(r['tn']):>12}  {int(r['fp']):>12}")
    print(f"actual overdue   {int(r['fn']):>12}  {int(r['tp']):>12}")


def main(argv=None):
    p = argparse.ArgumentParser(description="Train overdue-task classifiers")
    p.add_argument("--rows", type=int, default=5000)
    p.add_argument("--noise", type=float, default=1.0)
    p.add_argument("--seed", type=int, default=42)
    p.add_argument("--save", default=MODEL_PATH)
    args = p.parse_args(argv)

    df = generate(args.rows, args.seed, args.noise)
    print(f"{len(df)} tasks, overdue rate {df[TARGET].mean():.1%}")
    table, fitted, _ = compare(df, args.seed)
    cols = ["accuracy", "precision", "recall", "f1", "roc_auc"]
    print("\n" + table[cols].astype(float).round(3).to_string())
    for name in fitted:
        print_confusion(name, table.loc[name])

    best = table["f1"].astype(float).idxmax()
    os.makedirs(os.path.dirname(os.path.abspath(args.save)), exist_ok=True)
    joblib.dump({"model": fitted[best], "features": FEATURES, "name": best,
                 "metrics": table.loc[best, cols].astype(float).round(4).to_dict()}, args.save)
    print(f"\nbest by F1: {best} -> saved to {os.path.normpath(args.save)}")

    lr = fitted["logistic regression"]
    names = lr.named_steps["prep"].get_feature_names_out()
    coefs = pd.Series(lr.named_steps["clf"].coef_[0], index=names).sort_values()
    print("\nLogistic regression coefficients (positive = more likely overdue):")
    print(coefs.round(2).to_string())


if __name__ == "__main__":
    main()
