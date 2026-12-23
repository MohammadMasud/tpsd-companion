package com.tpsd.labs.ch11.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Task status and its allowed transitions. This enum IS the state machine drawn in
 * {@code uml/task-status-state.puml}: if you change one, change the other.
 *
 * <pre>
 *   TODO        -> IN_PROGRESS, DONE
 *   IN_PROGRESS -> TODO, DONE
 *   DONE        -> IN_PROGRESS   (reopen)
 * </pre>
 */
public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    DONE;

    public Set<TaskStatus> allowedNext() {
        return switch (this) {
            case TODO -> EnumSet.of(IN_PROGRESS, DONE);
            case IN_PROGRESS -> EnumSet.of(TODO, DONE);
            case DONE -> EnumSet.of(IN_PROGRESS);
        };
    }

    public boolean canTransitionTo(TaskStatus next) {
        return allowedNext().contains(next);
    }
}
