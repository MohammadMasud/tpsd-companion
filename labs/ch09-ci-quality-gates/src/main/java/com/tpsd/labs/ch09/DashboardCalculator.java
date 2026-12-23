package com.tpsd.labs.ch09;

import java.time.LocalDate;
import java.util.List;

/** Computes the capstone dashboard (US-6) plus a completion rate. */
public final class DashboardCalculator {

    /** A stored task as the dashboard sees it. */
    public record TaskRow(String status, LocalDate dueDate) {
    }

    public record Dashboard(long todo, long inProgress, long done, long overdue, int completionPercent) {
    }

    public Dashboard calculate(List<TaskRow> tasks, LocalDate today) {
        long todo = 0;
        long inProgress = 0;
        long done = 0;
        long overdue = 0;
        for (TaskRow task : tasks) {
            switch (task.status()) {
                case "TODO" -> todo++;
                case "IN_PROGRESS" -> inProgress++;
                case "DONE" -> done++;
                default -> throw new IllegalArgumentException("Unknown status: " + task.status());
            }
            if (isOverdue(task, today)) {
                overdue++;
            }
        }
        return new Dashboard(todo, inProgress, done, overdue, completionPercent(done, tasks.size()));
    }

    static boolean isOverdue(TaskRow task, LocalDate today) {
        return !"DONE".equals(task.status()) && task.dueDate() != null && task.dueDate().isBefore(today);
    }

    /** Rounded down; 0 when there are no tasks (instead of dividing by zero). */
    static int completionPercent(long done, int total) {
        if (total == 0) {
            return 0;
        }
        return (int) (done * 100 / total);
    }
}
