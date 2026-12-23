package com.tpsd.labs.ch03.functional;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskStatus;
import com.tpsd.labs.ch03.common.TaskSummarizer;
import com.tpsd.labs.ch03.common.TaskSummarizerContract;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Functional implementation")
class FunctionalSummarizerTest extends TaskSummarizerContract {

    @Override
    protected TaskSummarizer summarizer() {
        return new FunctionalSummarizer();
    }

    @Test
    void overduePredicateIsAValueYouCanPassAroundAndCompose() {
        Predicate<TaskRecord> overdue = FunctionalTaskReport.overdueOn(TODAY);
        Predicate<TaskRecord> overdueAndInProgress = overdue.and(t -> t.status() == TaskStatus.IN_PROGRESS);

        List<TaskRecord> tasks = List.of(
                new TaskRecord("a", TaskStatus.TODO, TODAY.minusDays(2)),
                new TaskRecord("b", TaskStatus.IN_PROGRESS, TODAY.minusDays(2)));

        assertThat(tasks.stream().filter(overdueAndInProgress).map(TaskRecord::title)).containsExactly("b");
    }

    @Test
    void countByStatusOnlyContainsStatusesThatOccur() {
        var counts = FunctionalTaskReport.countByStatus(List.of(new TaskRecord("a", TaskStatus.DONE, null)));
        assertThat(counts).containsOnlyKeys(TaskStatus.DONE);
    }
}
