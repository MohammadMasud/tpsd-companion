package com.tpsd.labs.ch02.kata;

import static com.tpsd.labs.ch02.kata.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Iteration 5. Rule: today's plan has every task that is not DONE, ordered by effective priority
 * (highest first), then due date (earliest first, no due date last), then title ignoring case.
 */
@Tag("kata")
@DisplayName("Rule 5: plan for today")
class PlanForTodayTest {

    private final TaskRules rules = new TaskRules();

    @Test
    void emptyListGivesEmptyPlan() {
        assertThat(rules.planForToday(List.of(), WED)).isEmpty();
    }

    @Test
    void leavesOutDoneTasks() {
        Task open = todo("Open", Priority.LOW, null);
        Task done = task("Done", TaskStatus.DONE, Priority.URGENT, WED);
        assertThat(rules.planForToday(List.of(open, done), WED)).containsExactly(open);
    }

    @Test
    void ordersByEffectivePriorityHighestFirst() {
        Task low = todo("Low", Priority.LOW, null);
        Task high = todo("High", Priority.HIGH, null);
        Task overdueLow = todo("Overdue low", Priority.LOW, MON); // effective URGENT
        assertThat(rules.planForToday(List.of(low, high, overdueLow), WED))
                .containsExactly(overdueLow, high, low);
    }

    @Test
    void breaksTiesByDueDateWithNoDueDateLast() {
        Task noDate = todo("No date", Priority.MEDIUM, null);
        Task nextWeek = todo("Next week", Priority.MEDIUM, NEXT_TUE);
        Task friday = todo("Friday", Priority.MEDIUM, FRI);
        assertThat(rules.planForToday(List.of(noDate, nextWeek, friday), MON))
                .containsExactly(friday, nextWeek, noDate);
    }

    @Test
    void breaksRemainingTiesByTitleIgnoringCase() {
        Task b = todo("banana", Priority.LOW, null);
        Task a = todo("Apple", Priority.LOW, null);
        Task c = todo("cherry", Priority.LOW, null);
        assertThat(rules.planForToday(List.of(b, c, a), MON)).containsExactly(a, b, c);
    }

    @Test
    void doesNotChangeTheInputList() {
        List<Task> input = new ArrayList<>(List.of(todo("B", Priority.LOW, null), todo("A", Priority.HIGH, null)));
        List<Task> copy = List.copyOf(input);
        rules.planForToday(input, MON);
        assertThat(input).containsExactlyElementsOf(copy);
    }
}
