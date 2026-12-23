package com.tpsd.labs.ch03.common;

import static com.tpsd.labs.ch03.common.TaskStatus.DONE;
import static com.tpsd.labs.ch03.common.TaskStatus.IN_PROGRESS;
import static com.tpsd.labs.ch03.common.TaskStatus.TODO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * ONE test suite, THREE implementations. Each paradigm has a subclass that only says
 * which {@link TaskSummarizer} to test. If an implementation passes, it meets the same
 * specification as the other two: the paradigm is an implementation detail.
 */
public abstract class TaskSummarizerContract {

    protected static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private static final LocalDate YESTERDAY = TODAY.minusDays(1);
    private static final LocalDate LAST_WEEK = TODAY.minusDays(7);
    private static final LocalDate TOMORROW = TODAY.plusDays(1);

    protected abstract TaskSummarizer summarizer();

    private TaskSummary summarize(TaskRecord... tasks) {
        return summarizer().summarize(List.of(tasks), TODAY);
    }

    @Test
    void emptyListGivesAllZeros() {
        TaskSummary summary = summarize();
        assertThat(summary.todo()).isZero();
        assertThat(summary.inProgress()).isZero();
        assertThat(summary.done()).isZero();
        assertThat(summary.overdueTitles()).isEmpty();
        assertThat(summary.sortedTitles()).isEmpty();
    }

    @Test
    void countsTasksByStatusIncludingZeroCounts() {
        TaskSummary summary = summarize(
                new TaskRecord("a", TODO, null),
                new TaskRecord("b", TODO, null),
                new TaskRecord("c", DONE, null));
        assertThat(summary.todo()).isEqualTo(2);
        assertThat(summary.inProgress()).isZero();
        assertThat(summary.done()).isEqualTo(1);
    }

    @Test
    void overdueMeansOpenAndDueBeforeToday() {
        TaskSummary summary = summarize(
                new TaskRecord("late todo", TODO, YESTERDAY),
                new TaskRecord("late in progress", IN_PROGRESS, YESTERDAY),
                new TaskRecord("late but done", DONE, YESTERDAY),
                new TaskRecord("due today", TODO, TODAY),
                new TaskRecord("due tomorrow", TODO, TOMORROW),
                new TaskRecord("no due date", TODO, null));
        assertThat(summary.overdueTitles()).containsExactlyInAnyOrder("late todo", "late in progress");
        assertThat(summary.overdue()).isEqualTo(2);
    }

    @Test
    void overdueTitlesAreOrderedByDueDateThenTitleIgnoringCase() {
        TaskSummary summary = summarize(
                new TaskRecord("zebra", TODO, YESTERDAY),
                new TaskRecord("Apple", TODO, YESTERDAY),
                new TaskRecord("oldest", IN_PROGRESS, LAST_WEEK));
        assertThat(summary.overdueTitles()).containsExactly("oldest", "Apple", "zebra");
    }

    @Test
    void sortedTitlesIgnoreCase() {
        TaskSummary summary = summarize(
                new TaskRecord("banana", TODO, null),
                new TaskRecord("Cherry", DONE, null),
                new TaskRecord("apple", IN_PROGRESS, null));
        assertThat(summary.sortedTitles()).containsExactly("apple", "banana", "Cherry");
    }

    @Test
    void titlesThatDifferOnlyInCaseHaveAStableOrder() {
        TaskSummary summary = summarize(
                new TaskRecord("apple", TODO, null),
                new TaskRecord("Apple", TODO, null));
        assertThat(summary.sortedTitles()).containsExactly("Apple", "apple");
    }

    @Test
    void doesNotModifyTheInput() {
        List<TaskRecord> input = new ArrayList<>(List.of(
                new TaskRecord("b", TODO, YESTERDAY),
                new TaskRecord("a", TODO, LAST_WEEK)));
        List<TaskRecord> before = List.copyOf(input);
        summarizer().summarize(input, TODAY);
        assertThat(input).containsExactlyElementsOf(before);
    }

    @Test
    void resultListsCannotBeModified() {
        TaskSummary summary = summarize(new TaskRecord("a", TODO, YESTERDAY));
        assertThat(summary.sortedTitles()).isUnmodifiable();
        assertThat(summary.overdueTitles()).isUnmodifiable();
    }

    @Test
    void sameInputGivesSameOutput() {
        List<TaskRecord> input = List.of(new TaskRecord("a", TODO, YESTERDAY), new TaskRecord("b", DONE, null));
        assertThat(summarizer().summarize(input, TODAY)).isEqualTo(summarizer().summarize(input, TODAY));
    }

    @Test
    void rejectsNullList() {
        assertThatNullPointerException().isThrownBy(() -> summarizer().summarize(null, TODAY));
    }
}
