package com.tpsd.labs.ch11.strategy;

import com.tpsd.labs.ch11.domain.Task;
import java.util.Comparator;
import java.time.LocalDate;

/**
 * STRATEGY: a family of interchangeable sorting algorithms behind one interface.
 * The {@link TaskBoard} (the context) doesn't know which one it is using. Compare it with
 * the book's {@code PaymentStrategy} example in Chapter 11.
 */
public interface TaskSortStrategy {

    Comparator<Task> comparator();

    /** Earliest due date first; tasks without a due date go last. */
    TaskSortStrategy BY_DUE_DATE = () ->
            Comparator.comparing((Task t) -> t.dueDate().orElse(LocalDate.MAX)).thenComparing(Task::title);

    /** Highest priority first, then earliest due date. */
    TaskSortStrategy BY_PRIORITY = () ->
            Comparator.comparing(Task::priority).reversed().thenComparing(BY_DUE_DATE.comparator());

    /** Alphabetical, ignoring case. */
    TaskSortStrategy BY_TITLE = () -> Comparator.comparing(Task::title, String.CASE_INSENSITIVE_ORDER);
}
