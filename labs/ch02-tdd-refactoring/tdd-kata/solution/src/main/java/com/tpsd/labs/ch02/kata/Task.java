package com.tpsd.labs.ch02.kata;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A task in the Task Manager. {@code dueDate} may be {@code null} (no deadline).
 * The compact constructor enforces the rules from capstone FR-3: a title of 1-120 characters.
 */
public record Task(String title, TaskStatus status, Priority priority, LocalDate dueDate) {

    public static final int MAX_TITLE_LENGTH = 120;

    public Task {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(priority, "priority");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title is required");
        }
        title = title.strip();
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("title must be at most " + MAX_TITLE_LENGTH + " characters");
        }
    }

    public boolean isDone() {
        return status == TaskStatus.DONE;
    }
}
