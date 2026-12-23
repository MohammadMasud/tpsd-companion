# Lab 02A: TDD kata for task due dates and priorities

## Book chapter(s) and section(s)

- **Chapter 5, "Test-Driven Development":** write the unit test first against a bare skeleton, watch it fail, then add code to make the tests pass one at a time.
- **Chapter 5, "Pair Programming":** one person writes the code while the other inspects it, suggests changes and improves it as it is written. The author once used pairing to redesign the most complex code in a system, and it came out with almost no bugs.
- **Chapter 2, "Why the development of Unit Tests should go in parallel":** the 70/30 split between developing logic and validating it, and why writing tests in parallel saves you from doing that 30% twice.
- **Chapter 2, "Best practices in software development":** #5 (base logic on true business indicators such as *status*, not on what the data happens to look like) and #9 (compare strings case-insensitively).

## Learning goals

By the end of this lab you can:

1. Run the **red → green → refactor** loop on purpose, one test at a time.
2. Read a failing test as a *specification* and write the least code that satisfies it.
3. Refactor safely once the tests are green, because the tests catch any mistake you make.
4. Work as the **driver** in a pair, with an AI agent as the **navigator**, and switch roles.
5. Write a *new* failing test for a new rule before writing any code for it.

## Prerequisites

- Java 21 and Maven 3.9 (or Docker; see below).
- JUnit 5 basics: `@Test` and assertions. The tests use AssertJ (`assertThat(...)`), which reads like plain English.
- Have read Chapter 5's sections on TDD and Pair Programming.

## The rules you are implementing

The rules come from the Task Manager capstone (`capstone/specs/01-product-spec.md`, FR-3 and FR-7). Each rule has its own test class:

| # | Rule | Test class |
|---|---|---|
| 1 | Default due date = created date + N **business days** (URGENT 0, HIGH 1, MEDIUM 3, LOW 5). It never falls on a weekend. | `DefaultDueDateTest` |
| 2 | A task is **overdue** when its due date is before today and its status is not `DONE`. | `OverdueTest` |
| 3 | A title is required, 1–120 characters, and stored trimmed. Status and priority are required. | `TitleValidationTest` |
| 4 | **Effective priority:** overdue becomes `URGENT`. Due today or tomorrow goes up one level, and `URGENT` is the ceiling. `DONE` tasks and tasks without a due date keep their priority. | `EffectivePriorityTest` |
| 5 | **Plan for today:** leave out `DONE` tasks, then sort by effective priority (highest first), then due date (earliest first, no date last), then title ignoring case. | `PlanForTodayTest` |

## How to run

```bash
cd labs/ch02-tdd-refactoring/tdd-kata/start

mvn test                          # all tests: red at first
mvn test -Dtest=OverdueTest       # one rule at a time (recommended)
mvn test -Dtest='OverdueTest#taskDueTodayIsNotOverdue'   # one test

# Compare with the reference solution
cd ../solution && mvn verify      # green: 34 tests
```

Docker alternative (no local Java needed):

```bash
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B test
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B test -Dtest=OverdueTest
```

> Add `-v "$HOME/.m2":/root/.m2` to the Docker command to reuse your Maven cache between runs.

## The loop: red, green, refactor

1. **Red.** Pick *one* failing test. Read it aloud and say what it expects. Run it and watch it fail for the reason you predicted (`UnsupportedOperationException: TODO: OverdueTest`).
2. **Green.** Write the *least* code that makes that one test pass. Hard-coding is allowed if it makes the test pass. The next test will force you to generalize.
3. **Refactor.** With everything green, improve the names, remove duplication and move logic to where it belongs. Run the tests after every small step.
4. Commit, then pick the next test.

The suggested order is rules 2 → 3 → 1 → 4 → 5, from easiest to hardest. Rule 4 reuses rule 2, and rule 5 reuses rule 4. That reuse is where the refactor step pays off.

## Pair programming roles, with the AI as navigator

| Role | Who | Does | Does **not** |
|---|---|---|---|
| **Driver** | You | Types the code. Owns every line that gets committed. | Paste code they can't explain. |
| **Navigator** | Your AI agent | Reviews each step. Points out missed edge cases, suggests the next test and names smells. | Write the whole solution in one go. |

Switch roles once, for rule 5: the agent drives, proposing small diffs one at a time, and *you* navigate. Chapter 5 points out that pairing removes the "tower of dependency", where only one person understands the code. Check that this is true for you: after the switch, could you explain every line?

## Exercises

1. **Rule 2: overdue (red to green).**
   *Acceptance criteria:* `mvn test -Dtest=OverdueTest` passes. `isOverdue` decides from `status` and `dueDate` only, as best practice #5 asks (true business indicators). You can explain why "due today" is *not* overdue.
2. **Rule 3: validation in the record.** Add a compact constructor to `Task`.
   *Acceptance criteria:* `TitleValidationTest` passes. A blank title throws `IllegalArgumentException`, and a null status or priority throws `NullPointerException`. The 120 limit is a named constant, not a magic number.
3. **Rule 1: business days.**
   *Acceptance criteria:* `DefaultDueDateTest` passes, including the Friday and weekend cases. After you reach green, **refactor**: move the "days per priority" numbers out of `TaskRules` (for example, into the `Priority` enum) while the tests stay green.
4. **Rules 4 and 5: reuse, don't copy.**
   *Acceptance criteria:* every test in `start/` passes (`mvn test` → 34 tests, 0 failures). `effectivePriority` calls `isOverdue` rather than repeating its logic, and `planForToday` does not change its input list.
5. **Your own red test: holidays.** The product owner asks that due dates also skip public holidays. **Write the failing test first**, for example a task created the day before a holiday. Then change the design so `TaskRules` receives a set of holidays through its constructor.
   *Acceptance criteria:* you have a new test that failed before your change, and now all tests pass. The existing tests still compile unchanged, so add a no-argument constructor that means "no holidays".
6. **Compare with `solution/`.**
   *Acceptance criteria:* you have written down two differences between your code and the solution, and for each, which version you prefer and why.

## Use your agent

Paste these prompts one at a time. Replace the `<...>` parts. The structure follows the book's advice: *define clearly, prompt effectively, iterate intelligently, validate rigorously.*

**Prompt 1: navigator, not author.**
```text
Role: You are my pair-programming NAVIGATOR. I am the DRIVER and I type all code.
Context: Java 21, JUnit 5, AssertJ. Project: labs/ch02-tdd-refactoring/tdd-kata/start.
  I am doing strict TDD: red -> green -> refactor, one test at a time.
Task: Look at <TestClassName> and the stub in TaskRules. Tell me:
  1) which single test I should make pass first and why,
  2) the smallest change that would make it pass (describe it, do NOT write the full method),
  3) what the NEXT test will force me to generalize.
Constraints: Do not write code for more than one test. Do not touch the test files.
Output: three short numbered answers.
```

**Prompt 2: review my green step.**
```text
Role: Senior Java reviewer.
Context: I just made <TestClassName> pass. My diff: <paste diff>.
Task: Review ONLY for: (a) logic derived from data instead of from status/business flags,
  (b) magic numbers, (c) duplication with existing methods, (d) missing edge cases
  that the tests don't cover yet.
Output: a table: issue | line | why it matters | suggested refactoring. If none, say so.
```

**Prompt 3: propose the next red test.**
```text
Context: Rules 1-5 are green. New requirement: due dates must also skip public holidays
  passed in as a Set<LocalDate>.
Task: Write ONE JUnit 5 test (AssertJ style, same naming as DefaultDueDateTest) that fails
  against the current code. Do not change production code.
Acceptance: the test compiles, fails for the right reason, and uses dates in March 2026.
```

**Prompt 4: switch roles (the agent drives).**
```text
You are now the DRIVER and I am the NAVIGATOR. Implement planForToday in TaskRules
in steps of at most 10 lines. After each step, stop, show the diff, and wait for me
to say "next". Explain which test each step is meant to turn green.
```

## Review the agent's output

Before you accept any suggestion, check:

- [ ] **I ran it.** The test went red for the reason I predicted, then green after the change.
- [ ] The agent did **not** edit, weaken or delete a test to make it pass.
- [ ] No more code was added than the current test needs, and nothing speculative ("you might also want...").
- [ ] Business logic uses `status`, `priority` and `dueDate`, not stand-ins (best practice #5).
- [ ] String comparisons that users can influence ignore case (best practice #9).
- [ ] No magic numbers: 120, the business-day counts and the "tomorrow" window have names.
- [ ] The input list is not modified, and the result is a new list.
- [ ] I can explain every line without looking at the chat.

## Reflection questions

1. Chapter 2 calls strict TDD "too extreme and relatively rare", while Chapter 5 says it is "getting momentum once again". After this kata, where do you stand, and does having an AI agent change your answer?
2. In which iteration did the **refactor** step matter most? What would have happened if you had skipped it?
3. Rule 2 says "due today is not overdue." Who decides a rule like that: you, the agent, or the product owner? How should the decision be recorded (see best practice #6, "document your assumptions")?
4. Did the AI navigator catch something you missed? Did it suggest something wrong that a test caught?
5. How did writing tests first change the *shape* of `TaskRules`'s API compared with how you would normally write it?
