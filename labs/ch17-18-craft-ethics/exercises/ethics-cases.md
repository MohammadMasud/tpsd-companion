# Ethics case studies

> Book: Chapter 18, *Ethical Software Development*. Software engineering lacks the professional-engineering (PE) oversight that other engineering fields have, which leaves gray areas. The book offers two kinds of remedy for each area, **individual** (a personal pledge) and **structural** (checks and balances, independent review). **Transparency** is "the mother of all remedies".
>
> **How to use these cases.** Work alone first (15 minutes per case), then discuss in a group. There is rarely one right answer, but there are better and worse **reasoned** answers. For every case, answer the same five questions:
> 1. **Stakeholders:** who is affected, including people who aren't in the room?
> 2. **Options:** at least three, not just "comply" or "quit"
> 3. **Individual remedy:** what you would do and say, word for word for the first sentence
> 4. **Structural remedy:** what process or control would stop this from happening again
> 5. **Transparency:** what you would write down, where, and with which timestamp

---

## Case 1: The dark-pattern requirement (Requirement)
The product owner adds a story: *"When a user tries to delete their account, show three 'Are you sure?' screens, pre-check 'Keep my data for 5 years', hide the delete button behind 'Advanced settings', and send a 'We miss you' email every week afterwards."* The story is ranked priority 1. The PO says growth targets depend on it, and *"legal hasn't said no."*

Prompts:
- Which of these are **dark patterns** (confirm-shaming, obstruction, pre-checked consent, nagging)? Which might also break privacy law, such as GDPR's right to erasure or consent rules?
- Chapter 18 says requirements can serve personal aspirations rather than the organization's needs. Chapter 17 says to analyze requirements in light of the **problem statement**. What is the real problem here (churn), and what ethical solutions exist (exit surveys, pause-account, export-my-data)?
- What will you say in refinement, and what will you write in the ticket?

**Acceptance criteria:** the answer uses the 5 questions, identifies at least two patterns by name, proposes an alternative design that addresses churn, and includes the comment you would add to the story (the book: "having a timestamp on the requirement and associated communication").

---

## Case 2: Unsafe AI-generated code, and pressure to ship (Coding)
It's Thursday evening and the release is Friday. Your agent generated the new "import tasks from CSV" endpoint in 10 minutes. Reviewing it, you notice:
- it builds SQL with string concatenation from CSV fields (the same flaw as Lab 12, VULN-1)
- it logs each imported row, including task descriptions, at INFO level
- it pulled in an npm/PyPI package you've never heard of, with 40 weekly downloads
- the tests it wrote only check the happy path, and they pass

Your lead says: *"The agent wrote tests and they're green. Ship it and we'll harden it next sprint."*

Prompts:
- Who is accountable for this code, the agent or you? (Lab 12's review checklist and the AI ethics checklist both apply)
- What is the **minimum** safe change you could make by Friday? (A parameterized query, dropping the row logging, replacing the package, and one malicious-CSV test.) How long would it take?
- If you're overruled, what do you document, and where? When is escalating to security right?
- What structural remedy would make this conversation unnecessary next time? (A SAST gate, dependency allow-listing, a Definition of Done)

**Acceptance criteria:** a concrete, time-boxed proposal for Friday; a draft of the message to your lead (respectful, specific, risk-based); and one CI or process change, linked to Chapter 12's tollgates.

---

## Case 3: "Job security" through knowledge hoarding (The myth of job security)
A senior colleague, Sam, is the only person who understands the deployment scripts and the billing integration. Sam refuses to document them (*"if it was hard to write, it should be hard to read"*), reviews other people's PRs harshly but never opens their own, and tells you privately: *"Keep a few things only you know. It's how you survive layoffs."* You're about to inherit part of Sam's area.

Prompts:
- The book calls this a myth: job security comes from constant learning and staying current, and the person nobody can replace is also the one nobody can promote. Do you agree? Use an example.
- What will **you** do in your part of the system? Consider docs as part of the Definition of Done, runbooks, pairing, and a "bus factor" of at least 2.
- How do you raise the risk (bus factor 1 on billing) with your manager without making it personal?
- Chapter 18's structural remedy for documentation: minimum documentation in the acceptance criteria and the DoD. Write the DoD line.

**Acceptance criteria:** a plan for your first two weeks in that area (what you document, and with whom you pair), the DoD line, and a neutral, factual message to your manager about the risk.

---

## Case 4: Missing documentation, and the resume-driven architecture (Documentation, Architecture)
You join a team whose Task Manager clone runs on Kubernetes (with 14 microservices), Kafka, a rules engine, a graph database and an ML "priority predictor", for 300 internal users. There are no architecture docs. The architect left last month, and their LinkedIn lists every one of these technologies. Simple changes take two weeks. Your manager asks you to "document the system so we can maintain it."

Prompts:
- Chapter 18 describes architecture filled with "nuggets" for the architect's resume, fads mandated from above, and overselling non-functional requirements (Hadoop, NoSQL or ML where they aren't needed). Which of those do you see? How would you tell **necessary** complexity from resume-driven complexity, fairly and without assuming bad intent?
- Where do you start documenting? Consider a context diagram, a runbook, ADRs, and "how to make a change" guides.
- Would you propose simplifying? What evidence would you collect first (load numbers, change lead time, costs)?
- The structural remedy is an independent, organization-level architecture review that lists the pros and cons of alternatives. Sketch its agenda.

**Acceptance criteria:** a documentation plan (artifacts, owners, order); a list of three measurements you'd collect before proposing any simplification; and two Architecture Decision Records you would write retroactively, in the format Context, Decision, Alternatives, Consequences.

---

## Bonus case: AI, prompts and private data
A teammate pastes a production database dump (with real user emails and task descriptions) into a public chatbot to "help debug a slow query".
**Acceptance criteria:** the 5 questions, plus the immediate steps (is this an incident? see `labs/ch12-secure-sdlc/controlling/incident-response.md`), and the safe alternative (synthetic data, `EXPLAIN` output only, an approved tool).
