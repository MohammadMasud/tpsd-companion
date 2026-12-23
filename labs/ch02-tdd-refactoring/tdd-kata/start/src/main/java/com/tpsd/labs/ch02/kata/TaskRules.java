package com.tpsd.labs.ch02.kata;

import java.time.LocalDate;
import java.util.List;

/**
 * The due-date and priority rules of the Task Manager.
 *
 * <p>Every method is a stub. The tests in src/test/java were written first (red).
 * Make them pass one at a time (green), then clean up (refactor). Read the README
 * for the order to follow and for the pair-programming roles.
 */
public final class TaskRules {

    /**
     * The default due date for a new task, counted in business days (Monday to Friday)
     * from the day it was created: URGENT 0, HIGH 1, MEDIUM 3, LOW 5.
     * A due date never falls on a weekend.
     */
    public LocalDate defaultDueDate(Priority priority, LocalDate createdOn) {
        throw new UnsupportedOperationException("TODO: DefaultDueDateTest");
    }

    /** A task is overdue when its due date is before today and it is not DONE. */
    public boolean isOverdue(Task task, LocalDate today) {
        throw new UnsupportedOperationException("TODO: OverdueTest");
    }

    /**
     * The priority to work with today: overdue tasks become URGENT, tasks due today or
     * tomorrow go up one level, DONE tasks and tasks without a due date keep theirs.
     */
    public Priority effectivePriority(Task task, LocalDate today) {
        throw new UnsupportedOperationException("TODO: EffectivePriorityTest");
    }

    /**
     * Today's plan: every task that is not DONE, highest effective priority first, then
     * earliest due date (no due date last), then title ignoring case.
     */
    public List<Task> planForToday(List<Task> tasks, LocalDate today) {
        throw new UnsupportedOperationException("TODO: PlanForTodayTest");
    }
}
