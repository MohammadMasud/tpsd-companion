package com.tpsd.taskmanager.task.dto;

import com.tpsd.taskmanager.task.entity.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Body of POST and PUT {@code /api/tasks} (FR-3). {@code status} defaults to {@code TODO}. */
public record TaskRequest(
        @NotBlank @Size(max = 120) String title,
        @Size(max = 2000) String description,
        TaskStatus status,
        LocalDate dueDate) {
}
