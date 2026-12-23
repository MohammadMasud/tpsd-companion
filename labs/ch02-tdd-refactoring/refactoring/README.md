# Lab 02B: Refactoring a legacy InvoiceCalculator

## Book chapter(s) and section(s)

- **Chapter 2, "Refactoring Essentials":** refactoring is a skill every professional developer must learn, and Agile makes it essential. Use your IDE's automated refactorings, and learn the catalog from Martin Fowler's *Refactoring*. The chapter names three basic moves: extract an interface or abstract class, pull a method up into the parent class, and extract a method from a large block of code.
- **Chapter 2, "Why the development of Unit Tests should go in parallel":** this lab shows what "After the fact Unit Testing" costs you. You have to reconstruct the expected behavior from code that has no tests.
- **Chapter 5, "Pair Programming":** the author's example of pairing to redesign the most complex code in a system, which then had almost no bugs.
- **Chapter 2, "Best practices in software development":** #9 (case-insensitive comparison). A characterization test pins a case-sensitivity bug on purpose.

## Learning goals

1. Explain what a **characterization test** is: a test that records what the code *does*, not what it *should* do.
2. Spot and name these code smells: **long method, duplicated code, magic numbers, primitive obsession, switch on type**.
3. Remove each smell in small, behavior-preserving steps, running the tests after each one.
4. Understand the limits of hand-picked tests, and use a **golden master** to compare old and new behavior over thousands of inputs.
5. Tell a *refactoring* apart from a *behavior change*, and handle each one differently.

## Prerequisites

- Lab 02A ([`../tdd-kata`](../tdd-kata/)) or basic JUnit 5 experience.
- Java enums with methods, records, and `BigDecimal` basics.
- An IDE with automated refactorings: IntelliJ IDEA, Eclipse or VS Code with the Java extension.

## The code

`start/src/main/java/.../InvoiceCalculator.java` calculates the monthly bill for a Task Manager subscription:

- **Plans:** `FREE` (up to 3 seats), `PRO` (8.00 per seat), `TEAM` (49.00 for up to 5 seats plus 7.00 per extra seat) and `ENTERPRISE` (12.00 per seat, minimum 20 seats, 15% off, storage included).
- **Volume discount:** 10% off PRO and TEAM from 10 seats.
- **Extra storage:** 0.25 per GB.
- **Coupons:** `STUDENT50` (half price, PRO only) and `WELCOME10` (10% off, capped at 20.00).
- **Tax:** US 7%, CA 13%, DE 19%, other countries 0%.

The code works and passes 22 characterization tests. It is also unpleasant to change.

## How to run

```bash
cd labs/ch02-tdd-refactoring/refactoring/start
mvn verify                      # 22 characterization tests, all green

cd ../solution
mvn verify                      # the same 22 tests, plus GoldenMasterTest
```

Docker alternative:

```bash
docker run --rm -v "$PWD":/app -w /app maven:3.9-eclipse-temurin-21 mvn -B test
```

**The rule for this lab:** the tests must be green after *every* step. If a test goes red, undo your last step. Don't debug forward.

## Exercises

1. **Find the smells.** Before you change anything, list each smell below with its line numbers in `start/`.

   | Smell | Hint |
   |---|---|
   | Long method | How many things does `generateInvoice` do? |
   | Duplicated code | Compare `generateInvoice` and `calculateTotal`. Also compare the PRO and TEAM volume discount, and the three tax branches. |
   | Magic numbers | `8.0`, `0.1`, `49.0`, `20`, `0.25`, `0.07`... |
   | Primitive obsession | Money as `double`, plan and coupon as `String`. |
   | Switch on type | `switch (planType)` plus scattered `planType.equals(...)` checks. |

   *Acceptance criteria:* a table with at least one location for each of the five smells, and one sentence on what each smell costs the *next* developer.

2. **Read the characterization tests.** Open `InvoiceCalculatorCharacterizationTest`.
   *Acceptance criteria:* you can name the two "quirks" the tests pin on purpose (`"1 seats"` and the case-sensitive plan code), and explain why we pin them instead of fixing them now.

3. **Extract method and introduce constants.** Pull plan pricing, storage, discount and tax into their own methods, and name every magic number.
   *Acceptance criteria:* `mvn test` is green, and no method in `InvoiceCalculator` is longer than about 20 lines.

4. **Remove the duplication.** Make `calculateTotal` reuse the same calculation as `generateInvoice`. One way is to return an `Invoice` object that has both the lines and the total.
   *Acceptance criteria:* green tests, and each pricing rule exists in exactly one place.

5. **Replace the switch with polymorphism.** Introduce a `Plan` enum with one constant per plan, where each constant prices itself. Do the same for coupons and tax rates.
   *Acceptance criteria:* green tests. No `switch` or `equals("PRO")` is left in `InvoiceCalculator`, and adding a new plan means adding one enum constant.

6. **Replace `double` with a `Money` value object** backed by `BigDecimal`.
   *Acceptance criteria:* the 22 tests are green. Then read `solution/.../GoldenMasterTest.java` and answer the question below.

7. **Golden master: a stretch exercise.** Copy the legacy class into your test folder as `LegacyInvoiceCalculator` and compare it with your refactored version over a grid of inputs (plans × seats × storage × countries × coupons).
   *Acceptance criteria:* your test runs at least 10,000 cases. It fails on any difference you can't explain, and it documents the differences you *can* explain.

### What the golden master finds (read this after exercise 6)

The 22 hand-picked tests pass on both versions. But `GoldenMasterTest` compares the two over 78,120 inputs and finds **184 cases that differ by one cent**. All of them are amounts that land exactly on half a cent, such as 9.50 + 7% tax = 10.165. `double` stores 10.165 as 10.16499999…, so the legacy code rounds it *down* to 10.16. `BigDecimal` rounds half up to 10.17.

So step 6 was not a pure refactoring. It fixed a real rounding bug, which means it is a **behavior change** on customer invoices. In a real team, that change gets its own commit and its own ticket, and someone from billing or finance signs off on it. It does not get buried in a "cleanup" pull request. A small set of hand-picked characterization tests can't see this kind of difference. This is why the book insists that testing must be *verifiable* (best practice #10).

## Use your agent

**Prompt 1: smell inventory (analysis only).**
```text
Role: Senior Java engineer doing a code review.
Context: Legacy class labs/ch02-tdd-refactoring/refactoring/start/src/main/java/com/tpsd/labs/ch02/refactoring/InvoiceCalculator.java.
  It is in production and must not change behavior.
Task: List every code smell you find. For each one give: smell name (Fowler's catalog),
  line numbers, the risk it creates, and the refactoring that removes it.
Constraints: Do NOT change any code. Group the findings under: long method, duplicated code,
  magic numbers, primitive obsession, switch on type, other.
Output: a markdown table.
```

**Prompt 2: one safe step at a time.**
```text
Role: My pair-programming partner. I am the navigator; you drive in tiny steps.
Context: Same class. Characterization tests: InvoiceCalculatorCharacterizationTest (must stay green).
Task: Perform ONLY this refactoring: <e.g. "Extract method: move the tax calculation into
  a private method taxFor(String countryCode, double amount)">.
Constraints: Keep every public method signature. Do not fix bugs, do not change output
  formatting, do not touch the tests. Show the diff, then stop.
Acceptance: `mvn test` stays green (22 tests).
```

**Prompt 3: characterization tests for code you don't trust.**
```text
Context: <paste a legacy method>.
Task: Write JUnit 5 characterization tests that record its CURRENT behavior, including
  anything that looks like a bug. Mark suspected bugs with a comment "pinned on purpose".
Constraints: Expected values must come from running the code, not from your reading of it.
  Tell me which inputs to run so I can capture the real outputs.
```

**Prompt 4: golden master.**
```text
Task: Write a JUnit 5 golden-master test that runs LegacyInvoiceCalculator and InvoiceCalculator
  over plans {FREE, PRO, TEAM, ENTERPRISE, null, "pro"} x seats 0..30 x storage 0..40 x
  countries {US, CA, DE, FR} x coupons {null, "", STUDENT50, WELCOME10, BOGUS}.
  Exceptions count as results (compare type and message).
Acceptance: prints the number of cases and the differences; fails on any difference.
```

## Review the agent's output

- [ ] **Tests unchanged.** The agent did not edit `InvoiceCalculatorCharacterizationTest` to make it pass. Check `git diff --stat`.
- [ ] **Signatures unchanged.** `generateInvoice(...)` and `calculateTotal(...)` keep their parameters and return types.
- [ ] **No silent "fixes".** The case-sensitive plan code and `"1 seats"` still behave the same. A fix belongs in a separate, deliberate change.
- [ ] **Exceptions unchanged.** Same type, same message (`Free plan allows at most 3 seats`).
- [ ] **Money is formatted with an explicit locale or BigDecimal**, so it doesn't depend on the machine's default locale (a German laptop prints `25,68`).
- [ ] **Each step was small** and the agent ran, or told you to run, the tests after it.
- [ ] Any change in rounding or arithmetic was called out as a **behavior change**.

## Reflection questions

1. The characterization tests passed on both versions, but the golden master found 184 differences. What does that tell you about how much to trust a green build?
2. Was replacing `double` with `BigDecimal` a refactoring? Who in your organization should approve a change that moves customer invoices by one cent?
3. Which smell did the agent find that you missed, and which did you find that it missed?
4. Chapter 2 compares "After the fact Unit Testing" with "Unit Testing in Parallel". How much easier would this lab have been if the original developer had written tests in parallel?
5. Chapter 5's author paired to redesign the most complex code in a system. Would you refactor billing code alone? Why or why not?
