package com.tpsd.labs.ch03.common;

import java.time.LocalDate;
import java.util.Objects;

/**
 * The shared INPUT for all three implementations: plain data, the way it arrives from
 * an API or a database row. {@code dueDate} may be {@code null}.
 */
public record TaskRecord(String title, TaskStatus status, LocalDate dueDate) {

    public TaskRecord {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(status, "status");
    }
}
