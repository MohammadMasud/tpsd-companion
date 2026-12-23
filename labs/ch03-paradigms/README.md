# Lab 03: One problem, three paradigms

## Book chapter(s) and section(s)

- **Chapter 3, *Programming Language*:**
  - **"Object-Oriented Programming":** objects are the basic building block, and the foundational principles are inheritance, encapsulation and polymorphism.
  - **"Functional Programming":** functions are the basic building block. They give the same result for the same input, keep data immutable, and are first-class values you can pass around.
  - **"Structured and Procedural Programming":** older styles. Code is organized into blocks, and in procedural code the program is a collection of procedures. C is the usual example.
  - **"Java":** learn the OOP principles *behind* the language, including abstract classes and interfaces, access modifiers, overriding and overloading. Also learn collections and lambda expressions, which let you write functional-style code in Java. The author's advice is that "the concepts always stay and the implementations change."
- **Chapter 11, "Object-Oriented Design":** inheritance, encapsulation and polymorphism as design principles. The OOP version here uses a small State pattern.

## Learning goals

1. Recognize the procedural, object-oriented and functional styles in real Java code.
2. Explain each style in the book's terms: *procedures and blocks*, *objects with encapsulated state and polymorphic behavior*, and *pure functions over immutable data*.
3. Use **one contract test suite** to prove that three different designs meet the same specification.
4. Choose a style for a problem, and explain the trade-offs to a teammate or a reviewer.

## Prerequisites

- Java basics: classes, interfaces, enums and records.
- Some familiarity with lambdas and `Stream`. The functional version explains itself in its comments.
- Read Chapter 3 up to and including the "Java" section.

## The problem

You are given a list of tasks (`TaskRecord`: title, status, due date) and today's date. Return a `TaskSummary` with:

- the counts of `TODO`, `IN_PROGRESS` and `DONE` tasks (this is the capstone's dashboard, US-6),
- the titles of **overdue** tasks (due before today and not `DONE`), earliest due date first, then by title ignoring case,
- all titles sorted ignoring case. This follows Chapter 2's best practice #9: don't trust users to type in the case you expect.

```
src/main/java/com/tpsd/labs/ch03/
├── common/        TaskRecord, TaskStatus, TaskSummary, and the TaskSummarizer interface
├── procedural/    ProceduralTaskReport: static procedures, arrays, loops, a hand-written insertion sort
├── oop/           Task, TaskState (with Todo, InProgress and Done subclasses), TaskList
└── functional/    FunctionalTaskReport: pure functions, streams, composed Predicates and Comparators
src/test/java/com/tpsd/labs/ch03/
├── common/TaskSummarizerContract.java   ← 10 tests, written once
└── */…SummarizerTest.java               ← each extends the contract and adds style-specific tests
```

## How to run

```bash
cd labs/ch03-paradigms
mvn verify                                   # 36 tests (10 contract tests × 3 implementations, plus 6 style-specific tests)
mvn test -Dtest=FunctionalSummarizerTest     # one implementation only
```

Docker alternative:

```bash
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B test
```

Explore interactively with **JShell**, the REPL that Chapter 3 recommends for learning:

```bash
mvn -q compile && jshell --class-path target/classes
jshell> import com.tpsd.labs.ch03.common.*; import java.time.*; import java.util.*;
jshell> var tasks = List.of(new TaskRecord("Pay rent", TaskStatus.TODO, LocalDate.now().minusDays(1)));
jshell> com.tpsd.labs.ch03.functional.FunctionalTaskReport.summarize(tasks, LocalDate.now())
```

## Comparing the trade-offs

| | Procedural / structured | Object-oriented | Functional |
|---|---|---|---|
| **Building block** | Procedure (a static method) and plain data (arrays) | An object that owns its state and behavior | A pure function. Data is immutable. |
| **How "overdue" is decided** | `if (status != DONE && ...)` inside a loop | `task.isOverdueOn(today)` asks its `TaskState`, which knows if it `isOpen()` (polymorphism) | `overdueOn(today)` *returns* a `Predicate`, which you then compose with `.and(...)` |
| **Where state lives** | Local variables and arrays you mutate | Inside objects, behind private fields (encapsulation) | Nowhere: new values are created and none are changed |
| **Adding a new *status*** (for example `BLOCKED`) | Change the array size, the `if` chain, and the index constants | Add one `TaskState` subclass. Callers don't change. | `groupingBy` picks it up automatically, but every `switch` must be updated |
| **Adding a new *query*** (for example "due this week") | Add one procedure | Add a method to `TaskList`, and possibly to `Task` | Add one function |
| **Testing** | Easy: data in, data out | Needs objects in the right state | Easiest: no setup, no mocks, same input gives the same output |
| **Concurrency** | You must guard shared arrays | You must guard mutable objects | Safe by design: `parallelStream()` works without locks |
| **Where it shines** | Small scripts, tight loops, code where performance is critical | Rich domains with rules and lifecycles (like a Task's status) | Data transformations, reporting, pipelines (like this summary) |
| **Risk** | Grows into spaghetti, and data and logic drift apart | Too many classes, deep hierarchies (Chapter 11 says avoid more than 3 levels) | Dense chains that are hard to debug, and confusion over Java's mix of mutable and immutable collections |

In practice, modern Java code uses **all three together**. Spring services are objects, their methods use streams inside, and somewhere at the bottom there is a plain loop. The skill is knowing *why* you chose each one.

## Exercises

1. **Read the three versions side by side.** For each one, write down where the overdue rule lives and how many lines it takes.
   *Acceptance criteria:* a three-row table with file, method and line count. You can say in one sentence why the OOP version never writes `status == DONE`.

2. **Add a rule to the contract first.** New requirement: `TaskSummary` gets a `dueSoonTitles` list for open tasks due today or tomorrow. Add the test to `TaskSummarizerContract` *first*, watch all three implementations fail, then implement it in each.
   *Acceptance criteria:* one new contract test, all 39 tests pass, and you have noted which paradigm was easiest to change.

3. **Add a status: the expression problem.** Add `BLOCKED` to `TaskStatus`. A blocked task counts as open, so it can be overdue.
   *Acceptance criteria:* the code compiles and all tests pass. You can name the places in each paradigm that you had to change, including the `switch` in `TaskState.of` that the compiler flagged for you.

4. **Break purity on purpose.** In `FunctionalTaskReport`, replace the `today` parameter with `LocalDate.now()`.
   *Acceptance criteria:* you can explain which contract test this makes unreliable, and why. Then revert the change.

5. **A fourth paradigm, written with your agent.** Ask the agent for a "data-oriented" implementation using a `sealed` interface, records and `switch` pattern matching (Java 21). Add `DataOrientedSummarizerTest extends TaskSummarizerContract`.
   *Acceptance criteria:* all contract tests pass for the new implementation, and you did not change a single contract test.

6. **Procedural without hand-written sorts.** Replace the insertion sorts with `Arrays.sort(array, comparator)`.
   *Acceptance criteria:* tests are green, and you have an answer to the question "is it still procedural?"

## Use your agent

**Prompt 1: explain the paradigms with my code.**
```text
Role: Java mentor for a new graduate.
Context: labs/ch03-paradigms has one problem solved three ways: procedural/, oop/, functional/.
Task: For EACH implementation, quote the 3-6 lines that best show its paradigm and explain
  them using these terms: procedure, encapsulation, polymorphism, inheritance, pure function,
  immutability, first-class function.
Constraints: Do not change code. Keep each explanation under 80 words.
Output: three sections with a code excerpt and an explanation each.
```

**Prompt 2: contract first, then implement.**
```text
Context: TaskSummarizerContract is the shared specification for three implementations.
Task: Step 1 - add ONE contract test for: <new rule>. Stop and show it to me.
  Step 2 (after I say go) - implement it in procedural, then OOP, then functional, keeping
  each implementation true to its paradigm (no streams in procedural/, no mutation in functional/).
Acceptance: `mvn test` green; no existing contract test changed.
```

**Prompt 3: a fourth implementation.**
```text
Task: Write com.tpsd.labs.ch03.dataoriented.DataOrientedSummarizer implementing TaskSummarizer
  using a sealed interface for task states, records, and switch pattern matching (Java 21).
  Then write DataOrientedSummarizerTest extending TaskSummarizerContract.
Constraints: Do not modify common/ or any existing test.
```

**Prompt 4: trade-off review.**
```text
Act as the reviewer of a pull request that rewrites ProceduralTaskReport in functional style.
List 3 arguments for merging and 3 against, specific to this codebase and team of junior developers.
```

## Review the agent's output

- [ ] Each implementation is **true to its paradigm**: no streams in `procedural/`, no setters or public mutable fields in `oop/`, and no mutation, I/O or `LocalDate.now()` in `functional/`.
- [ ] The agent did **not** change `TaskSummarizerContract` to make an implementation pass.
- [ ] Results are unmodifiable and the input list is untouched (the contract checks this, so make sure it still runs).
- [ ] Title comparisons ignore case, with a stable tie-breaker.
- [ ] Explanations use the book's terms correctly. For example, polymorphism is *behavior that varies by type*, not merely "having an interface".
- [ ] I ran `mvn test` myself, and the test count went up by the number of new tests I expected.

## Reflection questions

1. Chapter 3 says Java is an OOP language but that lambdas let you write functional-style code. After this lab, would you call modern Java "object-oriented"? Why?
2. Which version would you want to debug at 2 a.m. during a production incident? Which would you want to extend next quarter? Are they the same version?
3. The contract test let three very different designs share one specification. Where else could you use this technique, for example with two implementations of a repository?
4. The author advises: "don't just learn Java as a language, but learn the OOP principles behind the language." Which principle did this lab make clearer for you?
5. When your AI agent writes code, which paradigm does it tend to choose by default? How would you steer it?
