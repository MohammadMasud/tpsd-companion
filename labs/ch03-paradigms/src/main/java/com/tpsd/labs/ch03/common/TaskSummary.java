package com.tpsd.labs.ch03.common;

import java.util.List;

/**
 * The shared OUTPUT. It mirrors the capstone's {@code GET /api/tasks/summary} (US-6),
 * plus the titles of the overdue tasks and all titles sorted.
 *
 * @param overdueTitles titles of overdue tasks, earliest due date first, then title ignoring case
 * @param sortedTitles  every title, sorted ignoring case
 */
public record TaskSummary(long todo, long inProgress, long done,
                          List<String> overdueTitles, List<String> sortedTitles) {

    public TaskSummary {
        overdueTitles = List.copyOf(overdueTitles);
        sortedTitles = List.copyOf(sortedTitles);
    }

    public long overdue() {
        return overdueTitles.size();
    }
}
