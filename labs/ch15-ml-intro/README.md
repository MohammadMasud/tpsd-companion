# Lab 15: A first ML model that predicts overdue tasks

## Book chapter and sections
**Chapter 15: Transitioning into AI and Machine Learning** (pp. 208–211): *Machine Learning* (Tom Mitchell's definition: a program learns from experience **E** for tasks **T** if its performance **P** improves with E), *Machine Learning Algorithms* (classification, logistic regression, …) and *Machine Learning Model Development Environment* (Jupyter notebooks).

The book's message to traditionally trained programmers is that you don't have to become an ML specialist, but computing now mixes both worlds side by side, and you need to cope with that. It also stresses that a carefully prepared training dataset is the precursor of any successful ML. This lab gives you a complete, small, honest ML workflow on capstone data, plus the engineering step that developers usually own: exposing the model behind an API.

| Mitchell's term | In this lab |
|---|---|
| Task **T** | predict, at creation time, whether a Task Manager task will be overdue (FR-7: due date before today and status not DONE) |
| Experience **E** | 5,000 historical tasks with features and the known outcome (`src/data.py`) |
| Performance **P** | precision, recall, F1 and ROC AUC on a held-out test set |

## Learning goals
- Frame a product question as a supervised **classification** problem
- Use a **train/test split** properly, and keep preprocessing inside a **Pipeline** to avoid leakage
- Compare a **baseline**, **logistic regression** and a **random forest**, and explain why accuracy alone misleads
- Read a **confusion matrix**, and choose a **decision threshold** for the business cost of errors
- Spot **data leakage**
- Wrap a model in a validated HTTP **endpoint** (with your agent), and review that code like any other

## Prerequisites
- Python 3.10 or later, **or** Docker
- Packages: scikit-learn, pandas, numpy, joblib, pytest (`requirements.txt`). Optional: JupyterLab for the notebook

## How to run
```bash
cd labs/ch15-ml-intro
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt

python src/data.py            # peek at the synthetic data
python src/train.py           # compare models, save models/overdue_model.joblib
python src/predict.py         # score one example task
pytest -q                     # 11 tests

# Docker only
docker run --rm -v "$PWD":/lab -w /lab python:3.11-slim sh -c \
  "pip install -q -r requirements.txt && pytest -q && python src/train.py"

# Notebook
pip install jupyterlab && jupyter lab notebooks/ch15-overdue-model.ipynb
```

Example output of `python src/train.py` (5,000 rows, seed 42):
```
                     accuracy  precision  recall     f1  roc_auc
baseline (majority)     0.746      0.000   0.000  0.000    0.500
logistic regression     0.738      0.491   0.796  0.607    0.845
random forest           0.778      0.549   0.711  0.619    0.843
```
The baseline is "75% accurate" and completely useless: it never flags a task. Keep that in mind whenever someone quotes an accuracy number.

### Features (all known when the task is created, or within 24 hours)
| Feature | Meaning |
|---|---|
| `description_length` | characters in the description (vague or big tasks slip) |
| `days_until_due` | due date minus creation date |
| `status_changes_24h` | status changes in the first day (was it started quickly?) |
| `comments_24h` | comments in the first day |
| `assignee_open_tasks` | how many open tasks the assignee already has |
| `created_weekday` | Mon … Sun |
| `priority` | LOW, MEDIUM or HIGH (an extension beyond spec v1) |

The data is **synthetic**. The hidden rule that generates the label is written out in `src/data.py`, so you can check whether the models recover it. Real data is noisier, biased and incomplete.

## Exercises

### 1. Baseline first
Run `src/train.py`. Explain in your own words why the majority baseline has high accuracy and zero recall.
**Acceptance criteria:** two or three sentences that use the confusion matrix numbers. Add a second baseline (`DummyClassifier(strategy="stratified")`) to `build_models` and report its metrics.

### 2. Choose a threshold for the product
Product says missing an overdue task is three times worse than a false alarm. Using notebook section 4, choose the threshold that minimizes `3 × FN + 1 × FP` on the test set.
**Acceptance criteria:** the threshold, the cost at that threshold vs at 0.5, and one sentence on why you should tune it on a **validation** set rather than the test set. Then do it properly with a validation split.

### 3. What did it learn?
Compare the logistic regression coefficients and the random forest feature importances with the hidden rule in `src/data.py`.
**Acceptance criteria:** list which effects the models recovered correctly, and which they missed or mis-signed. Explain why a linear model struggles with the "very tight deadline" effect (`days_until_due <= 2`), and add a feature that fixes it.

### 4. Noise and data size
Run `python src/train.py --noise 2.5` and `--rows 500`, then `--rows 50000`.
**Acceptance criteria:** a table of F1 and ROC AUC across the four runs, plus a conclusion about the book's claim that the right training dataset is the precursor of successful ML.

### 5. Data leakage
Add a feature that is only known **after** the outcome, such as `days_late` or `final_status_changes`. Retrain.
**Acceptance criteria:** show the near-perfect metrics, explain why the model would fail in production, and write a test in `tests/test_model.py` that fails if any feature in `FEATURES` is derived from completion time.

### 6. Expose the model as an endpoint (with your agent)
Wrap `predict()` in a small HTTP service: `POST /api/tasks/overdue-risk` takes the feature JSON and returns `{ "overdueProbability": 0.73, "overdue": true, "model": "random forest" }`.
**Acceptance criteria:**
- Use FastAPI or Flask in `src/api.py`. The model loads **once** at startup, not per request
- Invalid input returns 400 with the spec's error shape (NFR-2: `status`, `error`, `message`, `path`, `timestamp`, `fieldErrors`), reusing `validate()`
- There is a `GET /health` endpoint that reports the model name and its training metrics
- Tests cover a valid request, a missing field, a wrong type and an unknown weekday
- The README explains how the Spring Boot capstone would call it (a separate service, with timeouts and a fallback when it's down)

Agent prompt to start with:
> *"In `labs/ch15-ml-intro`, create `src/api.py`: a FastAPI app exposing `POST /api/tasks/overdue-risk` that calls `predict.predict()`. Load the model bundle once at startup. Map `predict.InvalidTask` to HTTP 400 using this JSON error shape: {status, error, message, path, timestamp, fieldErrors}. Add `GET /health` returning the model name and metrics. Write pytest tests with FastAPI's TestClient first (valid request, missing field, wrong type, unknown weekday), then the implementation. Add the new dependencies to requirements.txt with version ranges. Do not change train.py or the model."*

## Use your agent
1. *"Explain precision, recall and F1 using this exact confusion matrix: (paste one). Which one should the Task Manager optimize if users hate false alarms?"*
2. *"Review `src/train.py` for data leakage and evaluation mistakes. Check scaling before the split, tuning on the test set, and non-stratified splits on imbalanced data."*
3. *"Add 5-fold cross-validation and a small grid search over random forest depth and `min_samples_leaf`. Report mean ± std F1. Keep the test set untouched until the final evaluation."*
4. The endpoint prompt in Exercise 6.

## Review the agent's output
- [ ] Is any preprocessing (scaling, encoding, imputation) fitted on the **full** dataset before the split? That is leakage. It must live inside the Pipeline.
- [ ] Did it tune hyperparameters or the threshold on the **test** set? Then the test score is optimistic.
- [ ] Does it report **only accuracy** on imbalanced data?
- [ ] Are the metrics reproducible (seeds set) and compared with a **baseline**?
- [ ] For the endpoint: does it load the model per request? Validate input? Leak stack traces? Log the full request body, which may contain user data?
- [ ] Did it pin or range the new dependencies, and do they really exist (check PyPI)?
- [ ] Would the features be **available at prediction time** in the real capstone? (`comments_24h` means the prediction can only run 24 hours after creation. Is that acceptable?)
- [ ] Fairness: could a feature act as a proxy for something you shouldn't use (for example the assignee's identity)? Chapter 18 asks you to question "cool" ML that isn't needed.

## Reflection questions
1. The book warns that ML is "heavily abused" by putting it where there is no real use case (Chapter 18). Is overdue prediction a real use case, or would a simple rule ("due in 2 days or less and not started") do just as well? Measure it.
2. What would you monitor in production to notice that the model has gone stale (data drift)?
3. Who is harmed by false positives and false negatives here, and how would the UI communicate uncertainty?
4. How would you explain a single prediction to a user who asks "why is my task flagged?"
5. What changes when an AI agent writes the training code and you only review it?
