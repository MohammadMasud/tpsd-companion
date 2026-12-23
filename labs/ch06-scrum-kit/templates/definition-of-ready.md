# Definition of Ready (DoR): Task Manager team

> Book: Chapter 6, "Definition of Ready". One of the two contracts (with the DoD) that keep disputes
> out of the sprint. It is a short statement the whole team agrees on, and the Product Owner respects
> it when a story is pulled into a sprint. Keep it short enough to hang on the wall.

A story can enter sprint planning only when **every** box is ticked:

- [ ] The story is written as *As a / I want / so that*, and says **what**, not **how**.
- [ ] It passes INVEST: Independent, Negotiable, Valuable, Estimable, Small, Testable.
- [ ] It has been refined and sized by the whole team (story points).
- [ ] It fits in one sprint; otherwise it has been split.
- [ ] Acceptance criteria are written and testable, including at least one error case.
- [ ] It has no open impediment or unresolved dependency.
- [ ] UI sketches or API contract changes are linked, where relevant.
- [ ] The Product Owner has ranked it in the product backlog.

**Litmus test (book):** the product backlog should hold 2-3 sprints of stories that meet this DoR.
Run `python -m scrumkit plan templates/product-backlog.csv --velocity examples/velocity_history.csv`
to see how many sprints of ready work you have.

_Agreed by the team on: ____ . Review it in a retrospective when it stops helping._
