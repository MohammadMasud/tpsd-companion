import json
from pathlib import Path

from detect import detect, main, parse

SAMPLE = Path(__file__).with_name("sample-security.log")


def ev(t, event, ip="10.0.0.9"):
    return json.dumps({"ts": f"2026-03-01T10:00:{t:02d}+00:00", "event": event, "ip": ip})


def test_brute_force_fires_once_at_threshold():
    lines = [ev(i, "auth.login_failed") for i in range(7)]
    alerts = detect(parse(lines), failed_logins=5, window=60)
    assert [a["rule"] for a in alerts] == ["R1-brute-force"]
    assert alerts[0]["count"] == 5


def test_slow_failures_outside_window_do_not_fire():
    lines = [json.dumps({"ts": f"2026-03-01T10:{m:02d}:00+00:00", "event": "auth.login_failed", "ip": "1.2.3.4"})
             for m in range(10)]  # one per minute
    assert detect(parse(lines), failed_logins=5, window=60) == []


def test_idor_probing_is_per_ip():
    lines = [ev(i, "access.denied_or_missing", ip="a") for i in range(5)] + \
            [ev(i, "access.denied_or_missing", ip="b") for i in range(10)]
    alerts = detect(parse(lines), denied_access=10)
    assert [(a["rule"], a["ip"]) for a in alerts] == [("R2-idor-probing", "b")]


def test_malformed_lines_are_ignored():
    assert detect(parse(["not json", "", '{"no_ts": 1}'])) == []


def test_sample_log_produces_alerts_and_nonzero_exit(capsys):
    assert main([str(SAMPLE)]) == 1
    rules = {json.loads(l)["rule"] for l in capsys.readouterr().out.splitlines()}
    assert rules == {"R1-brute-force", "R2-idor-probing", "R3-token-tamper"}
