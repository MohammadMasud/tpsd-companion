package com.tpsd.taskmanager.task.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.taskmanager.auth.User;
import com.tpsd.taskmanager.support.TestClocks;
import com.tpsd.taskmanager.support.TestData;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** FR-7: "overdue" means due date before today and status not DONE. */
class TaskTest {

    private static final LocalDate TODAY = TestClocks.TODAY;
    private final User owner = TestData.user(1L, "alice");

    private Task taskDue(LocalDate dueDate, TaskStatus status) {
        return new Task(owner, "t", null, status, dueDate, TestClocks.NOW);
    }

    @Test
    void dueYesterdayAndNotDoneIsOverdue() {
        assertThat(taskDue(TODAY.minusDays(1), TaskStatus.TODO).isOverdue(TODAY)).isTrue();
        assertThat(taskDue(TODAY.minusDays(1), TaskStatus.IN_PROGRESS).isOverdue(TODAY)).isTrue();
    }

    @Test
    @DisplayName("FR-7: a task due today is not overdue yet")
    void dueTodayIsNotOverdue() {
        assertThat(taskDue(TODAY, TaskStatus.TODO).isOverdue(TODAY)).isFalse();
    }

    @Test
    void doneTasksAreNeverOverdue() {
        assertThat(taskDue(TODAY.minusDays(30), TaskStatus.DONE).isOverdue(TODAY)).isFalse();
    }

    @Test
    void tasksWithoutDueDateAreNeverOverdue() {
        assertThat(taskDue(null, TaskStatus.TODO).isOverdue(TODAY)).isFalse();
    }

    @Test
    @DisplayName("FR-3: status defaults to TODO")
    void nullStatusDefaultsToTodo() {
        assertThat(taskDue(null, null).getStatus()).isEqualTo(TaskStatus.TODO);
    }
}
