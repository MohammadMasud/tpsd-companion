"""
A deliberately small "SIEM rule engine" for the JSON security events that
execution/fixed/app.py writes (one JSON object per line).

    python detect.py sample-security.log
    python detect.py sample-security.log --failed-logins 5 --window 60

It shows the idea behind Chapter 12, "Monitoring": prefer automated
monitoring to manual, and turn raw logs into a few actionable alerts. In a real
system these rules live in your log platform (CloudWatch Logs metric filters,
Elastic/Kibana alerting, Grafana Loki, Splunk, Datadog, and so on).
"""
import argparse
import json
import sys
from collections import defaultdict, deque
from datetime import datetime


def parse(lines):
    for line in lines:
        line = line.strip()
        if not line:
            continue
        try:
            event = json.loads(line)
            event["_t"] = datetime.fromisoformat(event["ts"]).timestamp()
            yield event
        except (ValueError, KeyError):
            continue  # malformed lines are skipped; count them in real life


def detect(events, failed_logins=5, denied_access=10, window=60):
    """Return a list of alert dicts.

    Rules (each over a sliding window of `window` seconds, per source IP):
      R1 brute force:   >= failed_logins  auth.login_failed
      R2 IDOR probing:  >= denied_access  access.denied_or_missing
      R3 token tamper:  any auth.invalid_token  (low severity, worth a look)
    """
    alerts = []
    windows = defaultdict(deque)
    fired = set()
    thresholds = {"auth.login_failed": ("R1-brute-force", failed_logins, "HIGH"),
                  "access.denied_or_missing": ("R2-idor-probing", denied_access, "HIGH")}
    for e in events:
        name = e.get("event")
        ip = e.get("ip", "?")
        if name == "auth.invalid_token":
            alerts.append({"rule": "R3-token-tamper", "severity": "LOW", "ip": ip, "ts": e["ts"]})
            continue
        if name not in thresholds:
            continue
        rule, limit, severity = thresholds[name]
        q = windows[(rule, ip)]
        q.append(e["_t"])
        while q and e["_t"] - q[0] > window:
            q.popleft()
        if len(q) >= limit and (rule, ip) not in fired:
            fired.add((rule, ip))
            alerts.append({"rule": rule, "severity": severity, "ip": ip,
                           "count": len(q), "window_s": window, "ts": e["ts"]})
    return alerts


def main(argv=None):
    p = argparse.ArgumentParser(description=__doc__.splitlines()[1])
    p.add_argument("logfile", nargs="?", default="-")
    p.add_argument("--failed-logins", type=int, default=5)
    p.add_argument("--denied-access", type=int, default=10)
    p.add_argument("--window", type=int, default=60)
    args = p.parse_args(argv)
    stream = sys.stdin if args.logfile == "-" else open(args.logfile)
    alerts = detect(parse(stream), args.failed_logins, args.denied_access, args.window)
    for a in alerts:
        print(json.dumps(a))
    return 1 if any(a["severity"] == "HIGH" for a in alerts) else 0


if __name__ == "__main__":
    sys.exit(main())
