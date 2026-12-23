# Lab 08: Quality strategies (`qualitykit`)

Four small command line tools that turn the testing strategies of Chapter 8 into something you can run
on the Task Manager capstone, then change with your AI agent.

| Command | Strategy in the book |
|---|---|
| `risk-rank` | Risk-Weighted Testing (RWT) |
| `impact-matrix` | Change Oriented Testing (COT) and its Change-Functionality Impact Matrix |
| `usage-plan` | Usage-Driven Testing with the third-quartile line |
| `sci` | Software Confidence Index (SCI), with history and trend |

## Book chapter and sections

**Chapter 8, Software Quality Management**
- "How much testing is enough for software?" (the Goldilocks principle, the 80-20 rule, releasing with a stated confidence)
- "Alternative strategies of Software Testing": Risk-Weighted Testing, Change Oriented Testing, Usage-Driven Testing
- "Quantifying the quality of the software: Software Confidence Index (SCI)" and the two skepticism sections after it

## Learning goals

By the end of this lab you can:

1. Explain why testing everything is the goal but not always possible, and when the book says a partial strategy is acceptable (management makes a conscious call, the system is not mission-critical).
2. Rank features by weighted risk, then cut the list by **time** (top-down until time runs out) or by **Pareto** (the smallest set that covers X% of risk).
3. Build a Change-Functionality Impact Matrix from a code-to-functionality mapping and a `git diff`, and publish it in a release note.
4. Turn a user survey into a "thorough vs smoke" test plan with a quantile line.
5. Compute an SCI from technical and business factors, explain every number in it, and track it across releases.

## How to run

Python 3.10 or later. From this folder:

```bash
python -m venv .venv && source .venv/bin/activate      # Windows: .venv\Scripts\activate
pip install -e '.[dev]'          # pytest + PyYAML; add ,chart for matplotlib: '.[dev,chart]'
pytest -q
```

No local Python 3.10? Use Docker:

```bash
docker run --rm -v "$PWD":/w -w /w python:3.11-slim sh -c "pip install -q -e '.[dev]' && pytest -q"
```

### Risk-Weighted Testing

`examples/risk_features.csv` rates every Task Manager feature from 1 to 5 on four dimensions and gives
the test effort in hours. `examples/risk_weights.csv` weights the dimensions.

```bash
cd examples
python -m qualitykit risk-rank risk_features.csv --weights risk_weights.csv              # full ranked list
python -m qualitykit risk-rank risk_features.csv --weights risk_weights.csv --hours 24   # QA has 3 days
python -m qualitykit risk-rank risk_features.csv --weights risk_weights.csv --pareto 80  # cover 80% of risk
python -m qualitykit risk-rank risk_features.csv --weights risk_weights.csv --pareto 80 --format md
```

Score = the sum of weight x rating. The output shows each feature's share of total risk, the cumulative
share, cumulative hours and where the cut-off falls, plus a label such as
`QA certified with 81% risk coverage`. The book asks you to attach a confidence figure like this when you
release on partial testing.

> Note: with `--hours`, the tool goes down the list **in order** and stops at the first feature that
> does not fit, as the book describes. It does not jump ahead to smaller features (see Exercise 2).

### Change Oriented Testing

`examples/impact_mapping.csv` maps code paths (wildcards allowed) to functionalities. The developers own
this file and hand it to QA before each test cycle. `examples/changed_files.txt` lists one release's changes.

```bash
python -m qualitykit impact-matrix impact_mapping.csv --changed changed_files.txt
python -m qualitykit impact-matrix impact_mapping.csv --changed changed_files.txt --compact -o impact.md
git diff --name-only main | python -m qualitykit impact-matrix impact_mapping.csv --changed -
python -m qualitykit impact-matrix impact_mapping.csv --git-diff main --repo ../../../capstone --strict
```

The output is a markdown matrix (changes as rows, functionalities as columns, X for impact), a
retest checklist, and a list of **changes with unknown impact**: files that match no rule. With
`--strict` the command exits with code 2 if any change has unknown impact, so you can use it as a CI gate.

### Usage-Driven Testing

`examples/usage_survey.csv` holds six users' rankings of ten features (rank 1 = used most).

```bash
python -m qualitykit usage-plan usage_survey.csv                    # line at the third quartile (0.75)
python -m qualitykit usage-plan usage_survey.csv --quantile 0.25    # strict reading: top quarter only
python -m qualitykit usage-plan usage_survey.csv --quantile 0.5 --format md
```

> **Interpretation, verify against the book.** The book says to "draw a line at the third quartile and
> test all the features thoroughly that fall within that bucket while leaving the rest to smoke only".
> This tool takes each feature's **mean rank**, puts the line at the 0.75 quantile of those mean ranks, and
> marks features at or below the line (more used) as THOROUGH. That works out to about the top three
> quarters. If you read the book as "only the top quarter is thorough", use `--quantile 0.25`.
> Surveys that collect scores (higher = more used) work with `--higher-is-better`.

### Software Confidence Index

```bash
python -m qualitykit sci sci_release_1.0.yaml --history sci_history.csv
python -m qualitykit sci sci_release_1.1.json --history sci_history.csv
python -m qualitykit sci sci_release_1.2.json --history sci_history.csv --chart sci_trend.png   # needs '.[chart]'
python -m qualitykit sci --history sci_history.csv           # trend only
python -m qualitykit sci sci_bad_weights.json                # fails: weights must sum to 10
```

What the tool takes from the book:

- **Technical factors** (defect density, effective coverage, static analysis findings, vulnerabilities,
  load-test benchmark, and so on): each measured value becomes a **point from 1 to 5** through thresholds.
  The book's example is defect density: under 2 per KLOC earns 5, from 20 to 25 earns 1, and
  in-between values get in-between points.
- **Business factors**: survey questions answered from 1 (extremely dissatisfied) to 5 (extremely
  satisfied). The point is the mean answer.
- Each set has weights that **must sum to 10**. The tool refuses a file where they do not.
- A factor scores **0** if its value is outside its `accepted_range`.
- Technical and business sides get **equal weight** by default. Set `alpha` (the technical share) to tilt
  the balance, as the book allows for software companies versus non-software organisations.

A technical factor can be scored three ways in the input file: `bands` (a list of `[threshold, point]`,
read in order), `best` + `worst` (linear interpolation between 1 and 5, clipped), or a `point` the team
already agreed on. Add `higher_is_better: true` for metrics like coverage.

> **Reconstructed formula, verify against the book.** The final SCI equation is an image in the PDF.
> This tool uses `T = Σ wᵢ·pᵢ` (0-50), `B = Σ wⱼ·pⱼ` (0-50) and `SCI = 2·(α·T + (1-α)·B)`, which is
> `T + B` with equal weighting. That is the simplest form that fits every stated property: weights of
> 10, points of 0-5, equal sides, and the book's 0-100 examples (85, 75, 55). The linear interpolation
> for `best`/`worst` is this lab's choice too: the book only says in-between values get in-between points.

## Exercises

1. **Change the weights, defend the ranking.** Change `risk_weights.csv` so that `likelihood` matters
   most. *Acceptance:* you can name the two features that moved most and explain why in one sentence each;
   `pytest` still passes.
2. **Risk density mode.** Add `--order density` to `risk-rank`, which sorts by risk score per test hour
   instead of raw score, so the Pareto line covers more risk for fewer hours. *Acceptance:* a new test
   proves that on `examples/risk_features.csv` `--order density --pareto 80` selects no more hours than
   the default order; the default behaviour is unchanged.
3. **Map the unknowns.** `impact-matrix` reports `OverdueBadge.tsx` as unknown impact. Add mapping
   rules so that `--strict` passes for `changed_files.txt` without a catch-all `*` rule.
   *Acceptance:* `python -m qualitykit impact-matrix impact_mapping.csv --changed changed_files.txt --strict`
   exits 0 and the retest list still contains Overdue highlight and Dashboard.
4. **Impact matrix in CI.** Write a GitHub Actions step for the capstone that runs `impact-matrix
   --git-diff origin/main` on every pull request and uploads the markdown as an artifact.
   *Acceptance:* the YAML is valid (`actionlint` or a dry run) and the step fails when a change has
   unknown impact.
5. **Your own survey.** Ask five classmates or colleagues to rank the Task Manager features, record
   it as CSV, and compare `--quantile 0.75` with `--quantile 0.25`. *Acceptance:* a short note (5-10
   lines) that says which reading of the book's rule you would defend to a QA lead and why.
6. **A new technical factor.** Add "mean time to restore (hours)" to `sci_release_1.2.json` and
   rebalance the technical weights so they still sum to 10. *Acceptance:* the SCI still computes, the
   history is updated, and you can explain the change in SCI between 1.1 and 1.2 factor by factor.
7. **Guard against gaming.** The book warns against metrics that reward bad behaviour (ELOC). Add a
   validation that rejects a technical factor with a weight above 4. *Acceptance:* a test shows the error
   message; the existing examples still pass.

## Use your agent

Paste these into Claude Code, Codex, Copilot or Cursor from this folder. Each one has a definition of
done, so you can check the result.

1. *"Read `src/qualitykit/risk.py` and its tests. Add an `--order density` option to `risk-rank` that ranks
   by score per test hour. Write the tests first, keep the existing behaviour as the default, and show me
   the `pytest -q` output."*
2. *"Read `examples/impact_mapping.csv` and the capstone's source tree under `../../capstone`. Propose
   mapping rules for any source files that are not covered. Do not use a catch-all rule. Show the rules
   as a diff and explain each one in a few words."*
3. *"Explain, with the numbers from `python -m qualitykit sci sci_release_1.2.json`, why the SCI went
   down from 1.1 to 1.2. Rank the factors by how much each contributed to the change."*
4. *"Write a GitHub Actions job that runs `qualitykit impact-matrix --git-diff origin/${{ github.base_ref }}
   --strict` on pull requests and posts the markdown as a job summary."*

## Review the agent's output

- [ ] Did it run `pytest -q` and show the output, rather than claim the tests pass?
- [ ] Are new options **additive**, so the default output is byte-for-byte unchanged?
- [ ] Does any new formula still match the book: weights sum to 10, 0 outside the accepted range, points 1-5?
- [ ] Did it change the examples to make the tests pass? Example data is a fixture; changes need a reason.
- [ ] For mapping rules: does each rule name a real path? Look at a few with `ls`.
- [ ] For CI YAML: is the git history fetched (`fetch-depth: 0`) so that `git diff` has a base to compare with?
- [ ] Are error messages clear enough for a QA engineer who never read the code?

## Reflection questions

1. The book says the goal of testing is to certify the software's behaviour by documenting the result. How does each of the four tools leave a written record?
2. Which of the three alternative strategies would have caught the book's story of a "perfectly working functionality" broken by a change to common code? Why not the other two?
3. When is it wrong to use any of these shortcuts? Think of the book's NASA and medical-equipment examples.
4. The SCI turns a release into one number. What do you lose? What does the book say about the GDP analogy, and do you agree?
5. Who in your team should own the impact mapping file, and what happens to Change Oriented Testing when nobody keeps it up to date?
