import pytest

from estimate import compare
from estimate.cli import main

TM = "task-manager"


def test_compare_worked_example(examples):
    c = compare.run(examples / TM / "compare.json")
    hours = {r.method: r.hours for r in c.results}
    assert hours["Function points"] == pytest.approx(592.2)
    assert hours["Use case points"] == pytest.approx(67 * 0.925 * 0.74 * 20)
    assert hours["Story points + velocity"] == 600
    assert hours["Delphi"] == 620
    assert hours["Bottom-up heuristic"] == 586
    assert c.median == pytest.approx(610)
    assert "LARGE GAP" in c.verdict  # COCOMO and UCP are outliers, which is the lesson
    assert {r.method for r in c.agreeing} == {"Function points", "Story points + velocity", "Delphi", "Bottom-up heuristic"}


@pytest.mark.parametrize("argv", [
    ["cocomo", "--kloc", "6", "--mode", "organic"],
    ["cocomo", "{ex}/cocomo.json", "--hours-per-pm", "152"],
    ["cocomo", "--kloc", "6", "--driver", "TOOL=VH"],
    ["fpa", "{ex}/fpa.json"],
    ["ucp", "{ex}/ucp.json"],
    ["velocity", "{ex}/velocities.csv", "--remaining", "67", "--sprint-weeks", "2"],
    ["cone", "--estimate", "610"],
    ["delphi", "{ex}/delphi.csv"],
    ["bottomup", "{ex}/bottom_up.csv"],
    ["triangulate", "{ex}/requirements.yaml"],
    ["choose", "--use-cases"],
    ["compare", "{ex}/compare.json"],
])
def test_every_command_runs(examples, argv, capsys):
    argv = [a.replace("{ex}", str(examples / TM)) for a in argv]
    assert main(argv) == 0
    assert capsys.readouterr().out.strip()


def test_error_exit_code(capsys):
    assert main(["cocomo"]) == 1
    assert "error" in capsys.readouterr().err
