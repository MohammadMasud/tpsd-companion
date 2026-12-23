import pytest

from estimate import choose, triangulate
from estimate._io import InputError, load_structured


def req(**kw):
    base = {"id": "R", "text": "t", "objective": "aligned", "mvp": "required", "tco": "low", "true_need": "need"}
    return base | kw


@pytest.mark.parametrize("kw,decision", [
    ({}, "accept"),
    ({"tco": "medium"}, "accept"),
    ({"tco": "medium", "mvp": "nice-to-have"}, "challenge"),
    ({"objective": "none"}, "challenge"),
    ({"objective": "none", "mvp": "not-needed"}, "reject"),
    ({"objective": "contradicts"}, "reject"),
    ({"true_need": ""}, "challenge"),
])
def test_decision_rules(kw, decision):
    assert triangulate.judge(req(**kw)).decision == decision


def test_bad_answer_is_rejected():
    with pytest.raises(InputError):
        triangulate.judge(req(mvp="maybe"))


def test_example_file(examples):
    verdicts = triangulate.judge_all(load_structured(examples / "task-manager" / "requirements.yaml"))
    assert [v.decision for v in verdicts] == ["accept", "accept", "accept", "challenge", "challenge", "reject", "reject"]


def test_interactive_interview():
    answers = iter(["R-9", "Dark mode", "partial", "nice to have", "low", "Eye strain at night"])
    r = triangulate.interview(lambda _prompt: next(answers))
    assert r["mvp"] == "nice-to-have"
    assert triangulate.judge(r).decision == "challenge"


def test_choose_agile_oop():
    picks = {a.model for a in choose.choose("oop", "agile", "mis", use_cases_written=True) if a.suitable}
    assert picks == {"ucp", "story-points", "delphi"}  # the book's Agile shortlist


def test_choose_waterfall_embedded():
    picks = {a.model for a in choose.choose("procedural", "waterfall", "embedded", historical_data=True) if a.suitable}
    assert "fpa" not in picks and "cocomo" in picks and "heuristic" in picks
