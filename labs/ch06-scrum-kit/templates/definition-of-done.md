# Definition of Done (DoD): Task Manager team

> Book: Chapter 6, "Definition of Done". The team-wide (global) acceptance criteria, kept out of the
> individual stories to avoid repeating them. A story is done only when its own acceptance criteria
> **and** this list are met.

- [ ] All tasks of the story are complete and **peer-reviewed** (pull request approved).
- [ ] All acceptance criteria pass, and there are automated tests for them.
- [ ] Unit and integration tests pass in CI; backend line coverage stays at 70% or more (NFR-3).
- [ ] No new critical or high findings from static analysis or the dependency scan.
- [ ] Errors use the standard JSON shape (NFR-2), and there are no secrets in the code (NFR-1).
- [ ] The software is deployed and working in the test (SQA) environment.
- [ ] API contract and README are updated if behaviour changed.
- [ ] The Product Owner has seen it working.
- [ ] The story is **closed the day its tasks finish**, not saved for the review (that keeps the
      burn-down falling steadily).
