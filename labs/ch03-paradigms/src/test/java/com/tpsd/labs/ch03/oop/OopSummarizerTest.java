package com.tpsd.labs.ch03.oop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tpsd.labs.ch03.common.TaskStatus;
import com.tpsd.labs.ch03.common.TaskSummarizer;
import com.tpsd.labs.ch03.common.TaskSummarizerContract;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Object-oriented implementation")
class OopSummarizerTest extends TaskSummarizerContract {

    @Override
    protected TaskSummarizer summarizer() {
        return new OopSummarizer();
    }

    @Test
    void behaviorMethodsMoveATaskThroughItsLifecycle() {
        Task task = new Task("Write report", TODAY.minusDays(1));
        assertThat(task.status()).isEqualTo(TaskStatus.TODO);
        assertThat(task.isOverdueOn(TODAY)).isTrue();

        task.start();
        assertThat(task.status()).isEqualTo(TaskStatus.IN_PROGRESS);

        task.complete();
        assertThat(task.status()).isEqualTo(TaskStatus.DONE);
        assertThat(task.isOverdueOn(TODAY)).as("done tasks are never overdue").isFalse();

        task.reopen();
        assertThat(task.status()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void stateRejectsInvalidTransitions() {
        Task task = new Task("Write report", null);
        task.complete();
        assertThatIllegalStateException().isThrownBy(task::start);
        assertThatIllegalStateException().isThrownBy(task::complete);
    }

    @Test
    void taskListDoesNotExposeItsInternalList() {
        TaskList list = new TaskList();
        list.add(new Task("a", LocalDate.of(2026, 1, 1)));
        assertThatThrownBy(() -> list.tasks().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThat(list.tasks()).hasSize(1);
    }
}
