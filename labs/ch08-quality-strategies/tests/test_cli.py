from qualitykit.cli import main


def test_risk_rank_cli(examples, capsys):
    rc = main(["risk-rank", str(examples / "risk_features.csv"), "--weights", str(examples / "risk_weights.csv"), "--pareto", "80"])
    out = capsys.readouterr().out
    assert rc == 0
    assert "cut-off: Pareto line at 80%" in out
    assert out.index("Log in and JWT") < out.index("Health endpoint")


def test_impact_matrix_cli(examples, capsys):
    rc = main(["impact-matrix", str(examples / "impact_mapping.csv"), "--changed", str(examples / "changed_files.txt")])
    out = capsys.readouterr().out
    assert rc == 0
    assert "- [ ] Overdue highlight" in out and "- [ ] Dashboard" in out
    assert "frontend/src/components/OverdueBadge.tsx" in out  # unknown impact is reported


def test_impact_matrix_strict_exit_code(examples):
    assert main(["impact-matrix", str(examples / "impact_mapping.csv"), "--changed", str(examples / "changed_files.txt"), "--strict"]) == 2


def test_usage_plan_cli(examples, capsys):
    assert main(["usage-plan", str(examples / "usage_survey.csv")]) == 0
    out = capsys.readouterr().out
    assert "THOROUGH" in out and "SMOKE" in out


def test_sci_cli_history(examples, tmp_path, capsys):
    hist = tmp_path / "hist.csv"
    assert main(["sci", str(examples / "sci_release_1.0.yaml"), "--history", str(hist)]) == 0
    assert main(["sci", str(examples / "sci_release_1.1.json"), "--history", str(hist)]) == 0
    out = capsys.readouterr().out
    assert "Trend" in out and "1.1" in out
    assert main(["sci", "--history", str(hist)]) == 0


def test_sci_cli_rejects_bad_weights(examples, capsys):
    assert main(["sci", str(examples / "sci_bad_weights.json")]) == 1
    assert "sum to 10" in capsys.readouterr().err
