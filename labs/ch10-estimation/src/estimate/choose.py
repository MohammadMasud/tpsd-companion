"""Choose the right estimation model, Chapter 10.

The book offers a selection matrix (printed as an image, missing from the text).
RECONSTRUCTED, verify against the book: the rules below come from the book's
prose about each model and about the matrix:

* With object-oriented technology almost every model can be used.
* With an Agile methodology the options narrow to Use Case Points, User Story
  Points and the Delphi method.
* LOC and COCOMO depend on lines of code and are weak for object-oriented work.
* FPA suits transaction-processing / MIS systems, not command-and-control,
  switching, systems or embedded software, and is awkward with use cases.
* UCP needs the use cases written first.
* Heuristic (analogy, top-down, bottom-up) needs historical data; Delphi needs
  access to experts.
* Whatever the matrix says, use two or three methods and compare: if they agree
  within 10-20 % go ahead; a wide gap means many unknowns.
"""

from __future__ import annotations

from dataclasses import dataclass

from estimate._io import InputError

MODELS = ["cocomo", "fpa", "ucp", "story-points", "delphi", "heuristic"]
NAMES = {
    "cocomo": "COCOMO (LOC based)",
    "fpa": "Function Point Analysis",
    "ucp": "Use Case Points",
    "story-points": "User Story Points + velocity",
    "delphi": "Delphi method",
    "heuristic": "Heuristic (analogy / bottom-up)",
}


@dataclass
class Advice:
    model: str
    suitable: bool
    reasons: list[str]


def choose(
    technology: str = "oop",
    methodology: str = "agile",
    domain: str = "mis",
    use_cases_written: bool = False,
    historical_data: bool = False,
    experts_available: bool = True,
) -> list[Advice]:
    if technology not in {"oop", "procedural"}:
        raise InputError("technology must be oop or procedural")
    if methodology not in {"agile", "iterative", "waterfall"}:
        raise InputError("methodology must be agile, iterative or waterfall")
    if domain not in {"mis", "embedded", "systems"}:
        raise InputError("domain must be mis, embedded or systems")

    out: dict[str, Advice] = {m: Advice(m, True, []) for m in MODELS}

    def no(model: str, why: str) -> None:
        out[model].suitable = False
        out[model].reasons.append(why)

    def note(model: str, why: str) -> None:
        out[model].reasons.append(why)

    if methodology == "agile":
        for m in ("cocomo", "fpa", "heuristic"):
            no(m, "the book narrows Agile projects to UCP, story points and Delphi")
    else:
        no("story-points", "story points need an Agile team with a measured velocity")
    if technology == "oop":
        no("cocomo", "lines of code make little sense as a size measure for OOP")
        note("fpa", "FPA is less effective with use-case-driven OO development")
    if domain != "mis":
        no("fpa", "FPA is inaccurate for embedded, systems or command-and-control software")
    else:
        note("fpa", "FPA is strong for transaction-processing / MIS applications")
    if not use_cases_written:
        no("ucp", "UCP cannot be computed until the use cases are written")
    if not historical_data:
        no("heuristic", "heuristic estimates need historical data from past projects")
    if not experts_available:
        no("delphi", "Delphi needs access to enough willing experts")
    for a in out.values():
        if a.suitable and not a.reasons:
            a.reasons.append("fits the given context")
    return list(out.values())
