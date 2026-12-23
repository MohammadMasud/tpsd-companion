"""
Generate a synthetic Task Manager dataset: tasks.csv and events.csv.

Pure Python (no Spark needed), deterministic with --seed.

    python src/generate_data.py --tasks 100000 --out data/generated
    -> data/generated/tasks.csv   (one row per task)
    -> data/generated/events.csv  (one row per event: CREATED, STATUS_CHANGED, COMMENTED, DUE_DATE_CHANGED)

The event log is what a real system would stream (in the book's vocabulary,
collected by Flume or Kafka). The tasks table is what an OLTP database holds
(imported in bulk by Sqoop or CDC).
"""
import argparse
import csv
import os
import random
from datetime import datetime, timedelta

STATUSES = ("TODO", "IN_PROGRESS", "DONE")
TITLE_WORDS = ("fix", "write", "review", "deploy", "design", "test", "refactor", "document",
               "login", "dashboard", "api", "report", "invoice", "migration", "pipeline", "release")
START = datetime(2025, 1, 1)
TASK_FIELDS = ["task_id", "user_id", "title", "description_length", "priority", "status",
               "created_at", "due_date", "completed_at"]
EVENT_FIELDS = ["event_id", "task_id", "user_id", "event_type", "from_status", "to_status", "ts"]


def make_task(task_id, rng, num_users):
    created = START + timedelta(minutes=rng.randrange(0, 365 * 24 * 60))
    due = (created + timedelta(days=rng.randint(1, 30))).date() if rng.random() < 0.85 else None
    status = rng.choices(STATUSES, weights=(0.3, 0.2, 0.5))[0]
    priority = rng.choices(("LOW", "MEDIUM", "HIGH"), weights=(0.3, 0.5, 0.2))[0]
    mean_hours = {"HIGH": 36, "MEDIUM": 72, "LOW": 150}[priority]   # high priority gets done faster
    completed = created + timedelta(hours=rng.expovariate(1 / mean_hours)) if status == "DONE" else None
    return {
        "task_id": task_id,
        "user_id": rng.randint(1, num_users),
        "title": " ".join(rng.sample(TITLE_WORDS, rng.randint(2, 4))),
        "description_length": int(rng.expovariate(1 / 200)),
        "priority": priority,
        "status": status,
        "created_at": created.isoformat(sep=" ", timespec="seconds"),
        "due_date": due.isoformat() if due else "",
        "completed_at": completed.isoformat(sep=" ", timespec="seconds") if completed else "",
    }


def events_for(task, rng, next_id):
    """Yield the event history that leads to the task's final status."""
    t = datetime.fromisoformat(task["created_at"])
    uid = task["user_id"]
    yield [next_id(), task["task_id"], uid, "CREATED", "", "TODO", t.isoformat(sep=" ")]
    path = {"TODO": [], "IN_PROGRESS": ["IN_PROGRESS"], "DONE": ["IN_PROGRESS", "DONE"]}[task["status"]]
    if task["status"] == "DONE" and rng.random() < 0.2:
        path = ["IN_PROGRESS", "TODO", "IN_PROGRESS", "DONE"]   # some tasks bounce back
    end = datetime.fromisoformat(task["completed_at"]) if task["completed_at"] else t + timedelta(days=3)
    prev = "TODO"
    for i, status in enumerate(path, start=1):
        ts = t + (end - t) * i / len(path)
        yield [next_id(), task["task_id"], uid, "STATUS_CHANGED", prev, status, ts.isoformat(sep=" ", timespec="seconds")]
        prev = status
    for _ in range(rng.randint(0, 3)):
        ts = t + timedelta(hours=rng.uniform(0, 96))
        yield [next_id(), task["task_id"], uid, "COMMENTED", "", "", ts.isoformat(sep=" ", timespec="seconds")]
    if task["due_date"] and rng.random() < 0.1:
        ts = t + timedelta(hours=rng.uniform(1, 48))
        yield [next_id(), task["task_id"], uid, "DUE_DATE_CHANGED", "", "", ts.isoformat(sep=" ", timespec="seconds")]


def generate(out_dir, num_tasks=100_000, num_users=1_000, seed=42):
    rng = random.Random(seed)
    os.makedirs(out_dir, exist_ok=True)
    counter = iter(range(1, 10**12))
    next_id = lambda: next(counter)  # noqa: E731
    n_events = 0
    with open(os.path.join(out_dir, "tasks.csv"), "w", newline="") as tf, \
         open(os.path.join(out_dir, "events.csv"), "w", newline="") as ef:
        tw = csv.DictWriter(tf, fieldnames=TASK_FIELDS)
        ew = csv.writer(ef)
        tw.writeheader()
        ew.writerow(EVENT_FIELDS)
        for task_id in range(1, num_tasks + 1):
            task = make_task(task_id, rng, num_users)
            tw.writerow(task)
            for row in events_for(task, rng, next_id):
                ew.writerow(row)
                n_events += 1
    return num_tasks, n_events


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__.splitlines()[1])
    p.add_argument("--tasks", type=int, default=100_000)
    p.add_argument("--users", type=int, default=1_000)
    p.add_argument("--seed", type=int, default=42)
    p.add_argument("--out", default="data/generated")
    args = p.parse_args(argv)
    n_tasks, n_events = generate(args.out, args.tasks, args.users, args.seed)
    print(f"wrote {n_tasks} tasks and {n_events} events to {args.out}/")


if __name__ == "__main__":
    main()
