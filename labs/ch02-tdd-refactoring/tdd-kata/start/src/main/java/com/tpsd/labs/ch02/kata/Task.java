package com.tpsd.labs.ch02.kata;

import java.time.LocalDate;

/**
 * A task in the Task Manager.
 *
 * <p>{@code dueDate} may be {@code null} (a task without a deadline).
 *
 * <p>TODO (TitleValidationTest): add a compact constructor that
 * <ul>
 *   <li>rejects a {@code null} status or priority with a NullPointerException,</li>
 *   <li>rejects a null, blank or longer-than-120-character title with an IllegalArgumentException,</li>
 *   <li>stores the title trimmed.</li>
 * </ul>
 */
public record Task(String title, TaskStatus status, Priority priority, LocalDate dueDate) {
}
