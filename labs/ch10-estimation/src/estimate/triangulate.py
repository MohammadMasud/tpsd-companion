"""Triangulation in software requirements, Chapter 10.

The book checks a business requirement against a triad, like a GPS fixing a
position from three satellites:

1. **Project business objective**: the first filter. A requirement that does not
   align with, or contradicts, the objective probably hides another motivation
   that needs to be unearthed.
2. **Minimum Viable Product (MVP)**: does the requirement pass the MVP test?
3. **Total Cost of Ownership (TCO)**: no feature is free; even a no-code feature
   carries a perpetual cost of testing and maintenance.

Finally, find the *true need* (the problem statement) behind the requirement,
because the requirement may be the requester's own solution to it.

The decision rules below are this lab's way of turning the triad into a verdict;
they are not from the book. Change them and see how the verdicts move.

* Each leg is ``pass``, ``weak`` or ``fail``.
* ``reject``: the requirement contradicts the objective, or two or more legs fail.
* ``accept``: no leg fails and at most one is weak.
* ``challenge``: everything else. Go back to the requester with the reasons.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from typing import Any, Callable

from estimate._io import InputError

OBJECTIVE = {
    "aligned": ("pass", "supports the project's business objective"),
    "partial": ("weak", "only partly supports the business objective"),
    "none": ("fail", "does not support the business objective: look for a hidden motivation"),
    "contradicts": ("fail", "contradicts the business objective"),
}
MVP = {
    "required": ("pass", "needed for the minimum viable product"),
    "nice-to-have": ("weak", "nice to have, not needed for the MVP: consider a later release"),
    "not-needed": ("fail", "fails the MVP test"),
}
TCO = {
    "low": ("pass", "low total cost of ownership"),
    "medium": ("weak", "noticeable ongoing cost: every future change must retest it"),
    "high": ("fail", "high perpetual cost of maintenance"),
}

QUESTIONS: list[tuple[str, str, dict[str, tuple[str, str]]]] = [
    ("objective", "Does it align with the project business objective?", OBJECTIVE),
    ("mvp", "Is it needed for the Minimum Viable Product?", MVP),
    ("tco", "What is its total cost of ownership over the product's life?", TCO),
]


@dataclass
class Verdict:
    id: str
    text: str
    decision: str
    legs: dict[str, str] = field(default_factory=dict)
    reasons: list[str] = field(default_factory=list)


def _norm(value: Any) -> str:
    return str(value or "").strip().lower().replace("_", "-").replace(" ", "-")


def judge(req: dict[str, Any]) -> Verdict:
    legs: dict[str, str] = {}
    reasons: list[str] = []
    for key, _, table in QUESTIONS:
        answer = _norm(req.get(key))
        if answer not in table:
            raise InputError(f"{req.get('id', '?')}: '{key}' must be one of {', '.join(table)}")
        status, reason = table[answer]
        legs[key] = status
        reasons.append(f"[{key}: {status}] {reason}")

    fails = sum(1 for s in legs.values() if s == "fail")
    weaks = sum(1 for s in legs.values() if s == "weak")
    if _norm(req.get("objective")) == "contradicts" or fails >= 2:
        decision = "reject"
    elif fails == 0 and weaks <= 1:
        decision = "accept"
    else:
        decision = "challenge"

    if not str(req.get("true_need", "")).strip():
        reasons.append("No true need recorded: ask 'what problem are you trying to solve?' before building")
        if decision == "accept":
            decision = "challenge"
    else:
        reasons.append(f"True need: {req['true_need']}")
    return Verdict(str(req.get("id", "?")), str(req.get("text", "")), decision, legs, reasons)


def judge_all(doc: dict[str, Any]) -> list[Verdict]:
    reqs = doc.get("requirements") if isinstance(doc, dict) else None
    if not reqs:
        raise InputError("triangulation file needs a 'requirements' list")
    return [judge(r) for r in reqs]


def interview(ask: Callable[[str], str] = input) -> dict[str, Any]:
    """Ask the triad questions one by one (used by ``estimate triangulate --interactive``)."""
    req: dict[str, Any] = {"id": ask("Requirement id: ").strip() or "R-?", "text": ask("Requirement: ").strip()}
    for key, question, table in QUESTIONS:
        options = "/".join(table)
        while True:
            answer = _norm(ask(f"{question} [{options}]: "))
            if answer in table:
                req[key] = answer
                break
            print(f"  please answer one of: {options}")
    req["true_need"] = ask("What is the true need (problem statement) behind it? ").strip()
    return req
