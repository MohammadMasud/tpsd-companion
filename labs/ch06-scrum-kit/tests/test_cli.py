from scrumkit.cli import main


def test_burndown_cli(lab, capsys):
    assert main(["burndown", str(lab / "examples" / "burndown_sprint6.csv"), "--days", "10"]) == 0
    out = capsys.readouterr().out
    assert "behind the ideal line" in out
    assert "Day 6: remaining went UP by 2" in out


def test_velocity_cli(lab, capsys):
    assert main(["velocity", str(lab / "examples" / "velocity_history.csv"), "--remaining", "67"]) == 0
    out = capsys.readouterr().out
    assert "Forecast capacity for the next sprint: 20.0" in out
    assert "67 points left in the backlog -> 3-4 sprints" in out


def test_plan_cli(lab, capsys):
    rc = main(["plan", str(lab / "templates" / "product-backlog.csv"), "--velocity", str(lab / "examples" / "velocity_history.csv")])
    out = capsys.readouterr().out
    assert rc == 0
    assert "US-5" in out and "Stopped at (did not fit): US-6" in out
    assert "2.3 sprints of ready work (healthy" in out


def test_tasks_cli_strict(lab, capsys):
    assert main(["tasks", str(lab / "examples" / "tasks_sprint6.csv")]) == 0
    assert main(["tasks", str(lab / "examples" / "tasks_sprint6.csv"), "--strict"]) == 2


def test_missing_capacity_is_an_error(lab, capsys):
    assert main(["plan", str(lab / "templates" / "product-backlog.csv")]) == 1
