package com.tpsd.taskmanager.task.dto;

/** Dashboard counts for the current user (US-6). */
public record TaskSummaryResponse(long todo, long inProgress, long done, long overdue) {
}
