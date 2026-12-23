# Architecture styles: N-tier, SOA and microservices

> Book: Chapter 11, *Software Architecture and Design*. Sections: "Conway's Law of Software Architecture", "N-Tier Architecture and Layered Architecture", "Service-Oriented Architecture (SOA)" and "Microservices Architecture".

The book separates **architecture** from **design**. Architecture is the high-level interaction between the components of a system. Design is the mid-level interaction between sub-components, and it keeps the code consistent with agreed principles. The patterns in this lab are design. This note covers architecture.

## The three styles in one table

| | N-tier / layered | Service-Oriented Architecture (SOA) | Microservices |
|---|---|---|---|
| **Book's idea** | Responsibilities split into self-contained tiers that talk through defined interfaces. In the *layered* specialization, a layer may only call the layer below it (like OSI or TCP/IP). | Service components for cohesive sets of business functions, *orchestrated* to automate business processes, across languages and platforms. | An offshoot of SOA: cohesive business services that share nothing, or as little as possible, talk through APIs behind an **API gateway**, and are deployed in containers (Docker). |
| **Unit of deployment** | One application (often one JAR or WAR) | Several services, often connected through an ESB | Many small services, each deployed independently |
| **Data** | One shared database | Often shared or synchronized | **Database per service** |
| **Typical communication** | In-process method calls | SOAP or XML over an Enterprise Service Bus, with orchestration | REST, gRPC or events. Each service owns its API, and the gateway does routing, load balancing and auth. |
| **Strengths** | Simple to build, test, debug and deploy. Transactions are easy. | Reuse of business functions across a large enterprise, and integration of heterogeneous systems | Independent deployment and scaling, team autonomy, fault isolation |
| **Costs** | The whole app scales and deploys as one. Layers can blur over time. | ESB complexity and central governance | Network failures, distributed data and consistency, observability, and much more DevOps |
| **Fits** | Most new products, small teams, the **capstone today** | Enterprises integrating many existing systems (EIA, Chapter 2) | Large organizations with many teams and parts of the system that clearly scale differently |

## The capstone is N-tier, on purpose

`uml/component.puml` shows the Task Manager capstone: a React SPA, then the REST controllers (presentation tier), then the services (business tier), then Spring Data JPA (data access tier), then PostgreSQL. It is one deployable backend. This is the right default for one team and one product.

**Conway's Law** (Chapter 11) applies here: a system's structure copies the communication structure of the organization that builds it. One small team naturally produces one well-layered application. Splitting into microservices *before* you have several teams usually produces a "distributed monolith": all the costs of microservices and none of the benefits.

## When would you split the capstone?

Split when the forces are real, not because it is fashionable. Signals:

1. **Independent scaling:** one capability, such as sending reminder e-mails, needs ten times the capacity of the rest.
2. **Independent release cadence:** one part changes daily while the rest changes monthly, and coordinated releases slow everyone down.
3. **Team boundaries:** separate teams own separate capabilities and keep blocking each other's deployments.
4. **Fault isolation:** a failure in one capability, such as a third-party calendar sync, must not take down task CRUD.
5. **Different technology needs:** for example, an ML service in Python (Chapter 15) next to the Java core.

Candidate seams in the capstone, from most to least natural:

| Candidate service | Why it might be a seam | Why you might wait |
|---|---|---|
| **Notifications** (e-mail reminders, the capstone's listed exercise) | Asynchronous, and triggered by events (Observer, scaled out). Failures must not block CRUD. | Until volume or a separate team justifies it, an in-process listener is enough. |
| **Identity / auth** (register, login, JWT) | Reusable across products, security-sensitive, changes rarely | A managed identity provider might be better than a service you build yourself |
| **Tasks** (CRUD, summary) | This is the core domain | Keep it as the "monolith core" |
| **Reporting / analytics** | Read-heavy, could use a separate read model | Premature without real data volume |

## Exercise (see the lab README, exercise 9)

Write a one-page **Architecture Decision Record (ADR)**: *"Should we split the capstone into services?"* Use this structure:

```markdown
# ADR-001: <Decision title>
Status: proposed | accepted | rejected
Context: <the forces: team size, load, release cadence, failure modes, Conway's Law>
Options: 1) stay N-tier  2) extract <X> as a service  3) full microservices
Decision: <choice and the signal that would make you revisit it>
Consequences: <what gets easier, what gets harder: testing, deployment, data consistency, monitoring>
```

Draw the "after" picture as a new PlantUML component diagram (`uml/component-split.puml`) that includes an API gateway and a database per service.
