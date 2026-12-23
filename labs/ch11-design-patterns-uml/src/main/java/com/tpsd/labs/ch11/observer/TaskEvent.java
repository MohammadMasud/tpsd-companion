package com.tpsd.labs.ch11.observer;

import com.tpsd.labs.ch11.domain.TaskStatus;

/** What observers are told about. A sealed interface, so a {@code switch} must handle every kind. */
public sealed interface TaskEvent {

    long taskId();

    String title();

    record TaskCreated(long taskId, String title) implements TaskEvent {
    }

    record TaskStatusChanged(long taskId, String title, TaskStatus from, TaskStatus to) implements TaskEvent {
    }
}
