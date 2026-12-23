# Lab 10: Requirements and estimation (`estimate`)

Calculators for every estimation model in Chapter 10, a requirement triangulation checker, and a worked
example that estimates the Task Manager capstone six ways and compares the results.

| Command | What it does |
|---|---|
| `cocomo` | COCOMO 81, basic and intermediate (organic, semi-detached, embedded; 15 cost drivers) |
| `fpa` | Function Point Analysis: EI, EO, EQ, ILF and EIF at low, average and high, plus the 14 GSCs and the VAF |
| `ucp` | Use Case Points: actors, use cases, TCF, EF and hours per UCP (default 20) |
| `velocity` | Story-point forecast from past velocities: best, likely and worst case in sprints |
| `cone` | Cone of uncertainty ranges for a point estimate at each phase, with an optional chart |
| `delphi` | Delphi rounds: median, spread, coefficient of variation, convergence, and who should explain |
| `bottomup` | Heuristic bottom-up estimate with best and worst cases and their average |
| `triangulate` | Check requirements against business objective, MVP and TCO: accept, challenge or reject |
| `choose` | Shortlist models for your context |
| `compare` | Run several methods from one config file and check whether they agree within 10-20% |

## Book chapter and sections

**Chapter 10** (requirements analysis and software cost estimation)
- "Requirement Analysis", "Use Case", "User Story" and the INVEST criteria
- "Triangulation in software requirements": business objective, MVP and total cost of ownership
- "Software Cost Estimation" and "Standard estimation models and methods": LOC/SLOC, COCOMO, Function
  Point Analysis, Use Case Points, User Story Points, Delphi, Heuristic
- "The cone of uncertainty"
- "Choose the right Estimation Model"
- "Software estimation best practices" and the communication best practices that follow

## Learning goals

1. Compute COCOMO, FPA and UCP estimates by hand and with the tool, and explain every intermediate number.
2. Forecast delivery from story points and velocity as a **range**, never one number.
3. Run a Delphi exercise and judge whether the experts have converged.
4. Present an estimate with the cone of uncertainty: a range that matches the project phase.
5. Challenge a requirement methodically with triangulation instead of opinion.
6. Choose two or three models for a project and interpret agreement or disagreement between them.

## How to run

Python 3.10 or later. From this folder:

```bash
python -m venv .venv && source .venv/bin/activate
pip install -e '.[dev]'           # pytest + PyYAML; add ,chart for matplotlib
pytest -q
```

Or with Docker: `docker run --rm -v "$PWD":/w -w /w python:3.11-slim sh -c "pip install -q -e '.[dev]' && pytest -q"`

All example inputs for the capstone are in `examples/task-manager/`:

```bash
E=examples/task-manager
python -m estimate cocomo --kloc 6 --mode organic                  # basic
python -m estimate cocomo $E/cocomo.json --hours-per-pm 152        # intermediate with cost drivers
python -m estimate cocomo --kloc 6 --driver ACAP=H --driver TOOL=VH
python -m estimate fpa $E/fpa.json
python -m estimate ucp $E/ucp.json
python -m estimate velocity $E/velocities.csv --remaining 67 --sprint-weeks 2
python -m estimate cone --estimate 610 --phase requirements
python -m estimate cone --estimate 610 --chart cone.png            # needs '.[chart]'
python -m estimate delphi $E/delphi.csv
python -m estimate bottomup $E/bottom_up.csv
python -m estimate triangulate $E/requirements.yaml
python -m estimate triangulate --interactive
python -m estimate choose --technology oop --methodology agile --use-cases
python -m estimate compare $E/compare.json
```

### Formulas used

| Model | Formula | Source |
|---|---|---|
| COCOMO basic | `E = a·KLOC^b` PM, `D = 2.5·E^d` months | Standard COCOMO 81 (Boehm). The book gives no equations; it refers to the COCOMO references. |
| COCOMO intermediate | `E = aᵢ·KLOC^b·EAF`, EAF = product of 15 driver multipliers | Standard COCOMO 81 |
| FPA | `UFP = Σ count·weight`; `VAF = 0.65 + 0.01·ΣVᵢ`; `FP = UFP·VAF` | **Reconstructed, verify against the book**: the VAF/VAM formula is an image; this is the standard IFPUG form, and the text confirms that Vᵢ is a 0-5 rating of 14 factors |
| UCP | `UUCP = Σ nᵢ·Wᵢ`; `TCF = 0.6 + 0.01·ΣTF`; `EF = 1.4 − 0.03·ΣEF`; `UCP = UUCP·TCF·EF`; hours = UCP·20 | Constants from the book's text. Actor, use case, TF and EF weight tables are Karner's standard values (the tables are not in the text) |
| Velocity | sprints = ⌈remaining / velocity⌉ for max, mean and min velocity | Chapter 6 "Sprint Velocity" and Chapter 10 "User Story Points" |
| Cone | low/high multipliers: 0.25-4, 0.5-2, 0.67-1.5, 0.8-1.25, 0.9-1.1, 1 | McConnell (2006), cited by the book; the book shows the cone as a figure |
| Delphi | median of the final round; converged when CV = σ/μ ≤ 15% | The book gives the four steps; the 15% threshold is this lab's choice |
| Bottom-up | target = (Σ best + Σ worst) / 2 | Best practices 1 and 8 |

## Worked example: estimating the Task Manager six ways

`examples/task-manager/compare.json` runs every method on the same scope (FR-1 to FR-7 and the NFRs in
`capstone/specs/01-product-spec.md`) and converts each one to hours with stated assumptions:

```text
$ python -m estimate compare examples/task-manager/compare.json
Method                   Hours  vs median  Size                                              Assumptions
COCOMO intermediate      1,694  +178%      6 KLOC, 11.1 PM, EAF 0.53                         152 hours per person-month; mode organic
Function points          592    -3%        47 UFP x VAF 1.05 = 49.4 FP                       12 hours per FP
Use case points          917    +50%       45.9 UCP                                          20 hours per UCP
Story points + velocity  600    -2%        67 pts / 20.0 per sprint = 4 sprints (range 3-4)  150 team hours per sprint
Delphi                   620    +2%        round 3 median, CV 6%                             experts estimated hours directly
Bottom-up heuristic      586    -4%        14 items, best 432 h / worst 740 h                target = (best + worst) / 2

Median 610 h; spread between highest and lowest: 189%
Verdict: LARGE GAP: many unknowns, be careful before committing; resolve the outliers first
Within 20% of the median: Function points, Story points + velocity, Delphi, Bottom-up heuristic

Phase 'Requirements complete': present 409-915 hours (cone of uncertainty around the median).
```

How to read it, following the book:

- **Four methods agree within about 5%** (FPA, velocity, Delphi, bottom-up). The book says that when two
  or three methods land within 10-20% of each other you can go with any of them.
- **COCOMO is far off.** It depends on a guess of lines of code. The book warns that LOC is the biggest
  source of estimation error and that COCOMO fits poorly with object-oriented work. Try `--kloc 3` and
  `--kloc 12` to see how much the answer depends on that guess.
- **UCP is 50% high.** Karner's 20 hours per UCP is a starting point, not a law. The book notes that
  UCP works best once your organisation has its own average hours per UCP from past projects. Is it the
  hours per UCP or the use case granularity?
- **What to tell the sponsor.** Do not say "610 hours". The requirements are complete, so the cone says
  409-915 hours. Say something like "about 600 hours, likely between 450 and 900, with 70% confidence of
  finishing within 700". Add the assumptions (team skill, hours per sprint) and the risks
  (communication best practices 2 to 7).

Hand calculations for FPA (UFP 47, VAF 1.05, FP 49.35) and UCP (UUCP 67, TCF 0.925, EF 0.74, UCP 45.86)
are written out step by step in `tests/test_fpa.py` and `tests/test_ucp.py`.

## Choosing a model

The book offers a selection matrix (a figure in the PDF). `python -m estimate choose` applies the rules
from the text around it. **Reconstructed from the prose, verify against the book's matrix:**

| Your context | What the book says |
|---|---|
| Object-oriented technology | Almost every model can be used, but LOC/COCOMO make little sense as a size measure for OOP |
| Agile methodology | The options narrow to **Use Case Points, User Story Points and Delphi** |
| Transaction processing / MIS | FPA is strong here; it can be derived from requirements and understood by non-technical users |
| Embedded, systems, command-and-control, switching | FPA is not accurate |
| Use cases not written yet | UCP cannot be computed until all use cases exist |
| Historical data from similar projects | Heuristic methods and estimation by analogy become reliable and cheap (best practice 6) |
| Access to experts | Delphi works, but choosing the wrong experts is its main risk |
| One-off project | Avoid empirical models that need repetition to mature (best practice 7) |

Whatever the matrix says, **use at least two or three methods and compare** (best practice 10). If they
agree within 10-20%, go ahead. A wide gap tells you the project still has many unknowns: remember the cone.

```bash
python -m estimate choose --technology oop --methodology agile --use-cases
python -m estimate choose --technology procedural --methodology waterfall --domain embedded --history
```

## Triangulation

`examples/task-manager/requirements.yaml` lists seven proposed requirements. Each one answers the book's
three questions (objective: `aligned/partial/none/contradicts`; MVP: `required/nice-to-have/not-needed`;
TCO: `low/medium/high`) plus the **true need** behind it.

The decision rules are **this lab's own**, not the book's: reject if the requirement contradicts the
objective or fails two legs; accept if no leg fails and at most one is weak; challenge otherwise. A
missing true need turns an accept into a challenge, because the book says to find the problem statement
first. Change the rules in `src/estimate/triangulate.py` and watch the verdicts move.

## Exercises

1. **Hand-calculate UCP.** On paper, compute UAW, UUCW, TCF, EF and UCP for `ucp.json` after you make
   "List, filter and sort tasks" a separate use case for each of list, filter and sort. *Acceptance:* your
   number matches `python -m estimate ucp` to one decimal place, and you can say why splitting use cases
   changes the size.
2. **Calibrate hours per UCP.** Pretend the capstone was finished in 640 hours. Compute your
   organisation's hours per UCP, then re-run `compare` with it. *Acceptance:* UCP falls within 20% of the
   median and you can explain why calibration is the book's best practice 11.
3. **Sensitivity of COCOMO.** Add a `cocomo sweep --from 3 --to 12 --step 1.5` subcommand that prints
   effort for a range of KLOC values. *Acceptance:* it has tests, and its output shows how a ±50% guess on
   KLOC moves the estimate.
4. **Confidence-level output.** Best practice 4 asks for confidence-level estimates. Add `--confidence`
   to `bottomup` that treats each item as a triangular distribution (best, (best+worst)/2, worst), runs
   a Monte Carlo simulation with the standard library `random` module (seeded), and prints the 50th,
   70th and 90th percentiles. *Acceptance:* a seeded test is deterministic, and P50 ≤ P70 ≤ P90.
5. **Run a real Delphi.** Give the capstone spec to three or more people, collect three rounds of
   estimates in a CSV, and run `delphi`. *Acceptance:* the CSV is committed, and a short note says whether
   it converged and what changed people's minds between rounds.
6. **Triangulate your own backlog.** Write five requirements for a feature you would add to the Task
   Manager (for example, reminders or sharing) and triangulate them. *Acceptance:* at least one
   "challenge" verdict comes with a rewritten requirement that would pass.
7. **Two-scope estimate.** Communication best practice 8 says to present more than one scope. Add a
   `scope` field to the bottom-up CSV (`mvp` or `full`) and print both totals. *Acceptance:* the MVP total
   is less than the full total, and tests cover both.

## Use your agent

1. *"Read `src/estimate/ucp.py` and `tests/test_ucp.py`. Then estimate a new use case, 'Share a task with
   another user', and add it to `examples/task-manager/ucp.json` with a justified number of transactions.
   Show the before and after UCP, and do not change any weights."*
2. *"Implement Exercise 4 (Monte Carlo confidence levels for `bottomup`) test-first. Use only the
   standard library and a fixed seed. Show the `pytest -q` output and one sample run."*
3. *"You are a sceptical project sponsor. Read the output of `python -m estimate compare
   examples/task-manager/compare.json` and write the three hardest questions you would ask the team.
   Then answer them using only the book's best practices."*
4. *"Compare the COCOMO 81 cost-driver multipliers in `src/estimate/cocomo.py` with a published table and
   list any differences. Do not edit the code; give me a table of findings with sources."*

## Review the agent's output

- [ ] Did it run the tests and show real output?
- [ ] Do hand-calculated tests still pass unchanged? An agent that edits an expected value to make a test
      pass has hidden a bug.
- [ ] Are new assumptions (hours per FP, focus hours, thresholds) **named and printed**, as the book's
      communication best practice 2 demands?
- [ ] Is every estimate shown as a range or with a confidence level, not a single number?
- [ ] Did it invent "standard" numbers? Ask for the source of every constant and check one yourself.
- [ ] For triangulation changes: does each verdict still list its reasons?

## Reflection questions

1. The book says an estimate is a "rough calculation", yet it is often treated as a commitment. How would you present the worked example so that it is not heard as a promise?
2. Four methods agreed and two did not. Is the agreement good news, or could the four share a hidden assumption?
3. Why can you not beat the cone of uncertainty, only be luckier? What actions narrow it on the capstone?
4. Story points cannot be compared across teams. What does that mean for a manager who wants one velocity chart for the whole department?
5. Pick one rejected requirement from the triangulation example. What is its true need, and is there a simpler solution that would pass all three legs?
