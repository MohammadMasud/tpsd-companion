package com.tpsd.labs.ch11.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Strategy: sorting and priority policies")
class StrategyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);

    private final Task report = Task.builder().title("report").priority(Priority.LOW).dueDate(TODAY.plusDays(1)).build();
    private final Task bug = Task.builder().title("Bug").priority(Priority.URGENT).dueDate(TODAY.plusDays(5)).build();
    private final Task chore = Task.builder().title("chore").priority(Priority.MEDIUM).build();

    @Test
    void theSameBoardSortsDifferentlyWhenTheStrategyIsSwapped() {
        TaskBoard board = new TaskBoard(TaskSortStrategy.BY_DUE_DATE);
        List<Task> tasks = List.of(chore, bug, report);

        assertThat(board.arrange(tasks)).containsExactly(report, bug, chore);

        board.setSortStrategy(TaskSortStrategy.BY_PRIORITY);
        assertThat(board.arrange(tasks)).containsExactly(bug, chore, report);

        board.setSortStrategy(TaskSortStrategy.BY_TITLE);
        assertThat(board.arrange(tasks)).containsExactly(bug, chore, report);
    }

    @Test
    void aNewStrategyIsJustALambda() {
        TaskSortStrategy byTitleLength = () -> java.util.Comparator.comparing((Task t) -> t.title().length());
        assertThat(new TaskBoard(byTitleLength).arrange(List.of(report, bug))).containsExactly(bug, report);
    }

    @Test
    void priorityPoliciesAreInterchangeable() {
        PriorityPolicy asDeclared = new AsDeclaredPolicy();
        PriorityPolicy deadlineDriven = new DeadlineDrivenPolicy(2);
        Task overdue = Task.builder().title("late").priority(Priority.LOW).dueDate(TODAY.minusDays(1)).build();

        assertThat(asDeclared.assess(report, TODAY)).isEqualTo(Priority.LOW);
        assertThat(deadlineDriven.assess(report, TODAY)).isEqualTo(Priority.HIGH);
        assertThat(deadlineDriven.assess(overdue, TODAY)).isEqualTo(Priority.URGENT);
        assertThat(deadlineDriven.assess(chore, TODAY)).as("no due date").isEqualTo(Priority.MEDIUM);
        assertThat(deadlineDriven.assess(bug, TODAY)).as("never lowers").isEqualTo(Priority.URGENT);
    }
}
