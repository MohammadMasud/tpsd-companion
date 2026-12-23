package com.tpsd.labs.ch02.kata;

import static com.tpsd.labs.ch02.kata.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Iteration 2. Rule (capstone FR-7): overdue = due date before today AND status is not DONE. */
@Tag("kata")
@DisplayName("Rule 2: overdue tasks")
class OverdueTest {

    private final TaskRules rules = new TaskRules();

    @ParameterizedTest
    @EnumSource(value = TaskStatus.class, names = {"TODO", "IN_PROGRESS"})
    void openTaskDueYesterdayIsOverdue(TaskStatus status) {
        Task task = task("Send report", status, Priority.MEDIUM, MON);
        assertThat(rules.isOverdue(task, TUE)).isTrue();
    }

    @Test
    void taskDueTodayIsNotOverdue() {
        assertThat(rules.isOverdue(todo("Send report", Priority.MEDIUM, TUE), TUE)).isFalse();
    }

    @Test
    void doneTaskIsNeverOverdue() {
        Task done = task("Send report", TaskStatus.DONE, Priority.MEDIUM, MON);
        assertThat(rules.isOverdue(done, NEXT_MON)).isFalse();
    }

    @Test
    void taskWithoutDueDateIsNeverOverdue() {
        assertThat(rules.isOverdue(todo("Someday", Priority.LOW, null), NEXT_MON)).isFalse();
    }
}
