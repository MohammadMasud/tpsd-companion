package com.tpsd.labs.ch02.kata;

import static com.tpsd.labs.ch02.kata.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Iteration 4. Rule: overdue tasks become URGENT; tasks due today or tomorrow go up one
 * level (URGENT is the ceiling); DONE tasks and tasks without a due date keep their priority.
 */
@Tag("kata")
@DisplayName("Rule 4: effective priority escalates as the deadline approaches")
class EffectivePriorityTest {

    private final TaskRules rules = new TaskRules();

    @Test
    void overdueTaskBecomesUrgent() {
        assertThat(rules.effectivePriority(todo("Fix login", Priority.LOW, MON), WED)).isEqualTo(Priority.URGENT);
    }

    @Test
    void taskDueTodayGoesUpOneLevel() {
        assertThat(rules.effectivePriority(todo("Fix login", Priority.LOW, WED), WED)).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void taskDueTomorrowGoesUpOneLevel() {
        assertThat(rules.effectivePriority(todo("Fix login", Priority.MEDIUM, THU), WED)).isEqualTo(Priority.HIGH);
    }

    @Test
    void highTaskDueTodayBecomesUrgentAndUrgentStaysUrgent() {
        assertThat(rules.effectivePriority(todo("Fix login", Priority.HIGH, WED), WED)).isEqualTo(Priority.URGENT);
        assertThat(rules.effectivePriority(todo("Fix login", Priority.URGENT, WED), WED)).isEqualTo(Priority.URGENT);
    }

    @Test
    void taskDueLaterKeepsItsPriority() {
        assertThat(rules.effectivePriority(todo("Fix login", Priority.LOW, FRI), WED)).isEqualTo(Priority.LOW);
    }

    @Test
    void doneTaskKeepsItsPriorityEvenIfPastDue() {
        Task done = task("Fix login", TaskStatus.DONE, Priority.LOW, MON);
        assertThat(rules.effectivePriority(done, WED)).isEqualTo(Priority.LOW);
    }

    @Test
    void taskWithoutDueDateKeepsItsPriority() {
        assertThat(rules.effectivePriority(todo("Fix login", Priority.MEDIUM, null), WED)).isEqualTo(Priority.MEDIUM);
    }
}
