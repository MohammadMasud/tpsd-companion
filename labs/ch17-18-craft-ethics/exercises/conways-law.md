# Exercise: Conway's Law

> Book: Chapter 18, *Conway's Law*: "Any organization that designs a system … will produce a design whose structure is a copy of the organization's communication structure" (Melvin E. Conway). The author's reading: "our systems architecture follows our comfort zone". We work with the people we're comfortable with. The remedy is to widen your network, so you widen the range of systems you know. In *Architecture and design*, the book warns that rapport and vested interests can push architecture away from what is right, and asks for organization-level architecture reviews with the pros and cons of alternatives.
>
> Modern practice adds the **inverse Conway maneuver**: design the team structure you want, so that the architecture you want follows.

## Part A: predict the architecture
**The organization.** A company builds the Task Manager. Here are its teams and how they talk:

```mermaid
flowchart LR
  subgraph NYC["New York"]
    FE["Web team (4)<br/>React"]
    MOB["Mobile team (3)<br/>iOS + Android"]
  end
  subgraph BLR["Bangalore"]
    API["Platform team (6)<br/>Java, owns 'the backend'"]
    DBA["DBA team (2)<br/>approves every schema change"]
  end
  subgraph REM["Remote"]
    NOTIF["Notifications contractor (2)<br/>Node.js, 6-month contract"]
    DATA["Analytics (1)<br/>reads the prod DB directly"]
  end
  FE -- "weekly sync" --- API
  MOB -- "tickets only" --- API
  API -- "change requests, 5-day SLA" --- DBA
  NOTIF -. "email, rarely" .- API
  DATA -. "nobody talks to them" .- DBA
```

**Tasks**
1. Draw the architecture this organization will **probably** produce. Consider:
   - Will web and mobile share one API, or will mobile get a different, lagging one? (Hint: "tickets only")
   - What will the 5-day DBA SLA do to the schema? Expect JSON blobs, "generic" columns, or teams avoiding migrations.
   - What happens to the notifications service when the contract ends?
   - What does "analytics reads the prod DB directly" do to the freedom to change the schema, and to performance (NFR-6)?
2. List **three predicted problems** and the communication path that causes each one.

**Acceptance criteria:** your diagram has one box per likely deployable or shared component, and each predicted problem is traced to a specific edge (or missing edge) in the org chart.

## Part B: redesign (inverse Conway)
Redesign the **teams** so that the architecture you want emerges. The target architecture is a single Task API (with a contract in `capstone/specs/02-openapi.yaml`) used by web and mobile, notifications that are owned long-term, an analytics read model that is separate from the OLTP DB (Lab 13 step 4, Lab 14), and schema changes owned by the team that owns the service.

**Acceptance criteria:**
- [ ] A new team diagram (Mermaid or a sketch) with team names, missions and owned components. Every component has exactly **one owning team** (Chapter 17: "Ensure the owner is assigned and known")
- [ ] The interaction mode for each team pair: *collaboration*, *X-as-a-service* (API with a contract) or *facilitating*
- [ ] What happens to the DBA role? (Hint: a facilitating or platform role with guardrails, instead of a gatekeeper)
- [ ] One paragraph on what **won't** change by redrawing boxes, such as time zones, trust and skills, and what you'd do about it

## Part C: your own experience
Think of a system you've worked on, at university, in an internship or on a club project. Did its structure mirror the people who built it?
**Acceptance criteria:** half a page with one concrete example, plus one thing you would do differently as a team member, not as a manager (for example "expanding the network of people you know", as the book suggests).

## Use your agent
- *"Here is our team structure and how the teams communicate (paste the Part A diagram). Predict the system architecture using Conway's Law, and list the risks. Then propose a team topology that would produce a single shared API with clear ownership."*

## Review the agent's output
- [ ] Did it just recommend "microservices" by default? Count the people. Fifteen people rarely need fifteen services.
- [ ] Does every component end up with exactly one owner?
- [ ] Did it consider people (contracts ending, time zones), or only boxes?
