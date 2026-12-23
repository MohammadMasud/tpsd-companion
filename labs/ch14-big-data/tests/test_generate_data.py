import csv

from generate_data import generate


def read(path):
    with open(path, newline="") as fh:
        return list(csv.DictReader(fh))


def test_generator_is_deterministic(tmp_path):
    a, b = tmp_path / "a", tmp_path / "b"
    generate(a, num_tasks=200, seed=7)
    generate(b, num_tasks=200, seed=7)
    assert (a / "events.csv").read_text() == (b / "events.csv").read_text()


def test_every_task_has_a_created_event_and_consistent_final_status(tmp_path):
    n_tasks, n_events = generate(tmp_path, num_tasks=500, seed=1)
    tasks = {r["task_id"]: r for r in read(tmp_path / "tasks.csv")}
    events = read(tmp_path / "events.csv")
    assert n_tasks == len(tasks) == 500 and n_events == len(events)

    created = {e["task_id"] for e in events if e["event_type"] == "CREATED"}
    assert created == set(tasks)

    last_status = {}
    for e in sorted(events, key=lambda e: (e["task_id"], e["ts"], int(e["event_id"]))):
        if e["event_type"] in ("CREATED", "STATUS_CHANGED"):
            last_status[e["task_id"]] = e["to_status"]
    assert all(last_status[tid] == t["status"] for tid, t in tasks.items())


def test_done_tasks_have_completed_at_and_others_do_not(tmp_path):
    generate(tmp_path, num_tasks=300, seed=3)
    for t in read(tmp_path / "tasks.csv"):
        assert bool(t["completed_at"]) == (t["status"] == "DONE")
