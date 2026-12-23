package com.tpsd.taskmanager.task.repository;

import com.tpsd.taskmanager.task.entity.TaskStatus;

/** Projection for the "count by status" aggregate query. */
public record StatusCount(TaskStatus status, long count) {
}
