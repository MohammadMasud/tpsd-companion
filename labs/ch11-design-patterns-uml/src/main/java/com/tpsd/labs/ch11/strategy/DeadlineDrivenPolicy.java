package com.tpsd.labs.ch11.strategy;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import java.time.LocalDate;

/** Overdue tasks are URGENT; tasks due within {@code warningDays} are at least HIGH. */
public final class DeadlineDrivenPolicy implements PriorityPolicy {

    private final int warningDays;

    public DeadlineDrivenPolicy(int warningDays) {
        if (warningDays < 0) {
            throw new IllegalArgumentException("warningDays must be >= 0");
        }
        this.warningDays = warningDays;
    }

    @Override
    public Priority assess(Task task, LocalDate today) {
        if (task.isOverdueOn(today)) {
            return Priority.URGENT;
        }
        boolean dueSoon = task.dueDate()
                .map(due -> !due.isAfter(today.plusDays(warningDays)))
                .orElse(false);
        if (dueSoon && task.priority().compareTo(Priority.HIGH) < 0) {
            return Priority.HIGH;
        }
        return task.priority();
    }
}
