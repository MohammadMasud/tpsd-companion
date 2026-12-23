package com.tpsd.labs.ch03.common;

import java.time.LocalDate;
import java.util.List;

/**
 * The common interface. Each paradigm provides one implementation, and one contract
 * test suite ({@code TaskSummarizerContract}) runs against all three.
 *
 * <p>Rules:
 * <ul>
 *   <li>Count tasks by status.</li>
 *   <li>A task is overdue when its due date is before {@code today} and it is not DONE.</li>
 *   <li>Overdue titles: earliest due date first, then title ignoring case.</li>
 *   <li>Sorted titles: all titles ignoring case (ties broken by exact text, so the order is stable).</li>
 *   <li>The input list is never modified.</li>
 * </ul>
 */
public interface TaskSummarizer {

    TaskSummary summarize(List<TaskRecord> tasks, LocalDate today);
}
