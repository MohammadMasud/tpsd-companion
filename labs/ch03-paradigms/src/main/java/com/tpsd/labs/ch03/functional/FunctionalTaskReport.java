package com.tpsd.labs.ch03.functional;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskStatus;
import com.tpsd.labs.ch03.common.TaskSummary;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * FUNCTIONAL style: pure functions over immutable data.
 *
 * <ul>
 *   <li><b>Pure:</b> every method's result depends only on its arguments. There is no field,
 *       no I/O and no clock, so {@code today} is a parameter and not {@code LocalDate.now()}.</li>
 *   <li><b>Immutable:</b> records in, records and unmodifiable lists out. Nothing is mutated.</li>
 *   <li><b>Functions are values:</b> {@link #overdueOn(LocalDate)} returns a {@link Predicate},
 *       and the comparators are composed with {@code thenComparing}.</li>
 *   <li><b>Declarative:</b> streams say <i>what</i> to compute, not <i>how</i> to loop.</li>
 * </ul>
 */
public final class FunctionalTaskReport {

    public static final Comparator<String> TITLE_ORDER =
            String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder());

    public static final Comparator<TaskRecord> BY_DUE_DATE_THEN_TITLE =
            Comparator.comparing(TaskRecord::dueDate).thenComparing(TaskRecord::title, TITLE_ORDER);

    private FunctionalTaskReport() {
    }

    /** A function that builds a function: "is this task overdue on {@code today}?" */
    public static Predicate<TaskRecord> overdueOn(LocalDate today) {
        Predicate<TaskRecord> open = task -> task.status() != TaskStatus.DONE;
        Predicate<TaskRecord> hasDueDate = task -> task.dueDate() != null;
        return open.and(hasDueDate).and(task -> task.dueDate().isBefore(today));
    }

    public static Map<TaskStatus, Long> countByStatus(List<TaskRecord> tasks) {
        return tasks.stream().collect(groupingBy(TaskRecord::status, counting()));
    }

    public static List<String> overdueTitles(List<TaskRecord> tasks, LocalDate today) {
        return tasks.stream()
                .filter(overdueOn(today))
                .sorted(BY_DUE_DATE_THEN_TITLE)
                .map(TaskRecord::title)
                .toList();
    }

    public static List<String> sortedTitles(List<TaskRecord> tasks) {
        return tasks.stream().map(TaskRecord::title).sorted(TITLE_ORDER).toList();
    }

    public static TaskSummary summarize(List<TaskRecord> tasks, LocalDate today) {
        Map<TaskStatus, Long> counts = countByStatus(tasks);
        Function<TaskStatus, Long> countOf = status -> counts.getOrDefault(status, 0L);
        return new TaskSummary(
                countOf.apply(TaskStatus.TODO),
                countOf.apply(TaskStatus.IN_PROGRESS),
                countOf.apply(TaskStatus.DONE),
                overdueTitles(tasks, today),
                sortedTitles(tasks));
    }
}
