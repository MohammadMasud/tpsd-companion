package com.tpsd.taskmanager.task.dto;

import com.tpsd.taskmanager.task.entity.Task;
import com.tpsd.taskmanager.task.entity.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;

/** The {@code Task} schema of the API. {@code overdue} is computed, never stored. */
public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        LocalDate dueDate,
        boolean overdue,
        Instant createdAt,
        Instant updatedAt) {

    public static TaskResponse from(Task task, LocalDate today) {
        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getDueDate(),
                task.isOverdue(today),
                task.getCreatedAt(),
                task.getUpdatedAt());
    }
}
