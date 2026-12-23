# Lab 11: Design patterns and UML on the Task Manager

## Book chapter(s) and section(s)

- **Chapter 11, *Software Architecture and Design*:**
  - **"Object-Oriented Design":** inheritance, encapsulation and polymorphism as low-level design principles.
  - **"Design Pattern"** and **"Object-Oriented Design Patterns":** proven recipes, cataloged by the Gang of Four. The book shows Singleton, Abstract Factory and Strategy, and lists Factory Method, State, Composite, Decorator, Chain of Responsibility and Command.
  - **"Unified Modeling Language"**, **"UML 2.0"** and **"Diagrams":** structural diagrams (class, component), behavioral diagrams (use case, state machine) and interaction diagrams (sequence).
  - **"Best practice for designing class diagram":** increase cohesion, reduce coupling, avoid a concrete superclass, prefer aggregation to specialization, and keep hierarchies to three levels or fewer.
  - **"Criticism of UML"** and **"Best Practices of Designing with UML".**
  - **"N-Tier", "SOA" and "Microservices":** see [`architecture-styles.md`](architecture-styles.md).
- **Chapter 2, "Design & share before you code":** sketch with UML until the design is clear enough to communicate, then let well-written code carry the design. Update the diagram only when the design changes fundamentally.

## Learning goals

1. Recognize eight patterns in realistic code and explain the problem each one solves: **Strategy, Observer, Factory, Builder, Decorator, Adapter, Singleton and Template Method**.
2. Explain why **Singleton** needs care: it is global state, hard to test, and only "single" per JVM.
3. Read and write the five UML diagrams the book describes in the most detail, as PlantUML text that lives in Git.
4. Use an AI agent to **reverse-engineer** a real codebase (the capstone) into a class diagram, and check the result against the code.
5. Choose between N-tier, SOA and microservices for a given situation, and record the decision.

## Prerequisites

- Java interfaces, abstract classes, enums, records and lambdas. Lab 03 is good preparation.
- Have read Chapter 11 through "Best Practices of Designing with UML".
- Optional, to render diagrams: the PlantUML extension for VS Code or IntelliJ, or Docker (see below).

## What's inside

```
src/main/java/com/tpsd/labs/ch11/
├── domain/      Task (immutable, with Builder), TaskStatus (the state machine), Priority
├── strategy/    TaskSortStrategy (BY_DUE_DATE, BY_PRIORITY, BY_TITLE), TaskBoard, PriorityPolicy (two policies)
├── observer/    TaskEventPublisher, TaskEventListener, TaskEvent (sealed), AuditTrailListener, CompletionNotifier
├── factory/     TaskFactory, TaskType (BUG, FEATURE, CHORE)
├── decorator/   Notifier, InMemoryNotifier, RetryingNotifier, RedactingNotifier
├── adapter/     CalendarPort, LegacyCalendarAdapter, thirdparty/LegacyCalendarClient (the "vendor SDK")
├── singleton/   IdGenerator, IdSequence (enum singleton), BookStyleSingleton (the book's lazy version)
├── template/    TaskReport (template method), MarkdownTaskReport, CsvTaskReport
└── app/         TaskService, TaskRepository, InMemoryTaskRepository (all the patterns working together)
uml/             patterns-class, task-creation-sequence, task-status-state, use-case, component (.puml)
architecture-styles.md
```

| Pattern | Problem in the Task Manager | Where | Test |
|---|---|---|---|
| **Strategy** | Users want different sort orders, and teams want different urgency rules | `strategy/` | `StrategyTest` |
| **Observer** | When a task's status changes, audit, notify and sync without the service knowing who is listening | `observer/` | `ObserverTest` |
| **Factory** | A "bug" and a "chore" need different defaults, and callers shouldn't repeat them | `factory/TaskFactory` | `TaskFactoryTest` |
| **Builder** | A task has two required fields and five optional ones, and it must never exist in an invalid state | `domain/Task.Builder` | `TaskBuilderTest` |
| **Decorator** | Add retries and PII redaction to *any* notifier without subclass explosion | `decorator/` | `DecoratorTest` |
| **Adapter** | A vendor calendar SDK has an API that doesn't fit our domain | `adapter/` | `AdapterTest` |
| **Singleton** | One id sequence per JVM. The lab also shows why you should depend on an interface instead. | `singleton/` | `SingletonTest` |
| **Template Method** | Markdown and CSV reports share the same skeleton but differ in their steps | `template/` | `TemplateMethodTest` |
| *State* (bonus) | Which status changes are legal | `domain/TaskStatus` | `TaskStatusTest` |
| *All together* | Create a task, then change its status | `app/TaskService` | `TaskServiceTest` |

## How to run

```bash
cd labs/ch11-design-patterns-uml
mvn verify                          # 39 tests
mvn test -Dtest=ObserverTest        # one pattern
```

Docker alternative:

```bash
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B test
```

Render the UML diagrams to PNG with Docker, no install needed:

```bash
docker run --rm -v "$PWD/uml":/data plantuml/plantuml -tpng /data/*.puml
# or check the syntax only:
docker run --rm -v "$PWD/uml":/data plantuml/plantuml -checkonly /data/*.puml
```

GitHub doesn't render `.puml` files directly. Generate the images and commit them, or view the files in your IDE.

## The UML diagrams

| File | UML 2.0 category | What it shows | Kept honest by |
|---|---|---|---|
| `uml/patterns-class.puml` | Structural: **class** | Every pattern in this lab, with visibility (`+ - #`), realization, association, aggregation and composition | Exercise 7 (have an agent diff it against the code) |
| `uml/task-creation-sequence.puml` | Interaction: **sequence** | `TaskService.create(BUG, ...)` with objects named `name : Class`, messages, returns and a loop over listeners | `TaskServiceTest.createUsesFactoryAssignsIdSavesAndPublishes` |
| `uml/task-status-state.puml` | Behavioral: **state machine** | TODO, IN_PROGRESS and DONE, with events, actions, a composite "Open" state and a guard | `TaskStatusTest` (one row per arrow) |
| `uml/use-case.puml` | Behavioral: **use case** | The capstone's FR-1 to FR-7, with actors, a system boundary, `<<include>>` (the book's "uses") and `<<extend>>` | The capstone spec |
| `uml/component.puml` | Structural: **component** | The capstone as an N-tier system, with provided and required interfaces | `architecture-styles.md` |

**About the book's criticism of UML:** it can be imprecise, weak for distributed systems, silent on UI, and slow to draw. Diagrams *as text* answer the last point. They sit in Git, show up in diffs and get reviewed in pull requests, and an agent can generate or update them. The book's best practice still applies: "always keep your design up-to-date with the coding". The tests in the right-hand column above are one way to enforce that.

## Exercises

1. **Name the pattern.** For each pattern in the table, write one sentence in this form: "Without it, the code would …".
   *Acceptance criteria:* eight sentences, each naming a concrete smell that the pattern prevents (for example, "a `switch` on sort type in `TaskBoard`").

2. **Add a strategy.** Add `TaskSortStrategy.BY_OVERDUE_FIRST`, which puts overdue tasks first, then sorts by priority. Write the test first.
   *Acceptance criteria:* a new test in `StrategyTest`, green, and `TaskBoard` is unchanged.

3. **Add an observer.** Add a `CalendarSyncListener` that calls `CalendarPort.addDeadline` when a task is created. This combines Observer and Adapter.
   *Acceptance criteria:* a test proves that a created task with a due date ends up in `LegacyCalendarClient.entries()`, and that `TaskService` has no new import.

4. **From Factory to Abstract Factory.** The book's example is `CarFactory` with `EconomyCarFactory` and `LuxuryCarFactory`. Refactor `TaskFactory` into a `TaskFactory` interface with `BugFactory`, `FeatureFactory` and `ChoreFactory`, selected through a `Map<TaskType, TaskFactory>`.
   *Acceptance criteria:* `TaskFactoryTest` passes with only setup changes. Then write two or three sentences on whether the extra classes were worth it *here*.

5. **Break the Singleton.** Write a test that calls `BookStyleSingleton.getInstance()` from 100 threads at the same time, with a short sleep added in the constructor, and show that you get more than one instance. Then fix it in two different ways: an enum, and the holder idiom.
   *Acceptance criteria:* a test that demonstrates the race, which you may leave `@Disabled` with an explanation, and two fixed versions with passing tests.

6. **Decorator order matters.** Compare `Retrying(Redacting(x))` with `Redacting(Retrying(x))`.
   *Acceptance criteria:* a test or a written explanation of when the order changes behavior, for example when redaction itself can fail.

7. **Reverse-engineer the capstone with an agent.** Point your agent at `../../capstone/backend/src/main/java` and have it produce `uml/capstone-class.puml` (prompt 2 below). Then *verify* the diagram yourself.
   *Acceptance criteria:* the diagram renders without errors, and every class in it exists in the code. You have checked at least five relationships (association, dependency or realization) by opening the source files. You have listed anything the agent got wrong, such as invented methods, wrong multiplicities or missing classes. If the capstone layout has changed, adapt the path.

8. **Sequence diagram from the capstone.** Draw `uml/capstone-update-task-sequence.puml` for `PUT /api/tasks/{id}`, from the controller through the service and repository, including the path where another user's task returns 404 (FR-6).
   *Acceptance criteria:* it uses an `alt` fragment for found and not-found, and the participants match the real class names.

9. **Architecture decision.** Read [`architecture-styles.md`](architecture-styles.md). Write `ADR-001` (the template is in that file) answering: *"Should we split the capstone into services, and if so, which one first?"* Draw the "after" picture as `uml/component-split.puml`.
   *Acceptance criteria:* the ADR names at least three forces (for example team size, load, release cadence or Conway's Law), compares at least two options, and states the signal that would make you revisit the decision.

## Use your agent

**Prompt 1: pattern tutor.**
```text
Role: Senior Java engineer mentoring a new graduate on GoF patterns.
Context: labs/ch11-design-patterns-uml. Book: Chapter 11 "Design Pattern".
Task: For the <Observer> pattern in this repo: (1) state the problem it solves here in one
  sentence, (2) name each GoF role (Subject, Observer, ConcreteObserver...) and the class that
  plays it, (3) show what TaskService would look like WITHOUT the pattern, (4) give one situation
  where using this pattern would be over-engineering.
Constraints: Use only classes that exist in the repo; quote file paths.
```

**Prompt 2: reverse-engineer a class diagram.**
```text
Role: Software architect.
Context: Spring Boot backend at capstone/backend/src/main/java.
Task: Produce a PlantUML class diagram (uml/capstone-class.puml) of the domain, service,
  repository and controller packages.
Rules: - Only include classes, fields and methods that exist. Do not invent anything.
       - Show visibility (+ - #), realization (..|>), composition/aggregation where ownership is clear,
         and dependencies (..>) from controllers to services to repositories.
       - Group by package. Omit getters/setters and framework annotations.
       - After the diagram, list every relationship you were UNSURE about, with the file to check.
Output: the .puml file content, then the "unsure" list.
```

**Prompt 3: keep diagram and code in sync.**
```text
Compare uml/task-status-state.puml with domain/TaskStatus.java and TaskStatusTest.
List every transition that appears in one but not the others. Do not change files; report only.
```

**Prompt 4: architecture review.**
```text
Role: Principal engineer reviewing an architecture proposal.
Context: <paste your ADR-001> and uml/component.puml. Team: 4 developers, one product.
Task: Argue AGAINST the proposal as strongly as you honestly can, then say what evidence
  would change your mind. Reference Conway's Law and the costs of distributed systems.
```

## Review the agent's output

- [ ] **Diagrams:** every class, method and relationship exists in the code. Agents often invent plausible-looking methods, so open the file and check.
- [ ] **Diagrams:** they render (`plantuml -checkonly`), and the arrow types are correct: `<|--` is inheritance, `<|..` is realization, `*--` is composition, `o--` is aggregation and `..>` is dependency.
- [ ] **Patterns:** the agent didn't add a pattern where a plain method would do (over-engineering is a smell too).
- [ ] **Singleton:** no new `INSTANCE` calls buried inside business classes. Dependencies come in through constructors.
- [ ] **Observer:** a failing listener can't break the main operation, and there is a test for that.
- [ ] **Hierarchies are three levels deep or fewer**, superclasses are abstract, and aggregation is preferred to specialization (Chapter 11 best practices).
- [ ] The ADR's arguments are specific to *this* capstone, not generic microservices marketing.
- [ ] `mvn verify` passes, and the test count went up by the number of tests you added.

## Reflection questions

1. Which pattern in this lab did you already use without knowing its name? Does having the name help in code reviews?
2. Strategy and Template Method can solve similar problems. When would you pick composition (Strategy) over inheritance (Template Method)? Which one does Chapter 11's "use aggregation more than specialization" favor?
3. After exercise 7, how much of the agent's diagram did you have to correct? What does that tell you about trusting generated design documents?
4. The book criticizes UML as rigid and slow to draw. Did diagrams-as-text change that for you? What *doesn't* PlantUML fix?
5. Conway's Law says the system copies the organization. If your capstone team doubled in size, which part of the architecture would you expect to come under pressure first?
