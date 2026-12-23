package com.tpsd.labs.ch11.observer;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The SUBJECT of the Observer pattern. The service that changes a task's status only
 * knows this publisher, not who is listening, so adding an e-mail notifier or an audit
 * log does not touch the service (low coupling, Chapter 11 best practice #5).
 *
 * <p>One failing listener must not stop the others or roll back the status change.
 * Failures are collected and can be inspected.
 */
public final class TaskEventPublisher {

    private final List<TaskEventListener> listeners = new CopyOnWriteArrayList<>();
    private final List<String> failures = new CopyOnWriteArrayList<>();

    public void subscribe(TaskEventListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public void unsubscribe(TaskEventListener listener) {
        listeners.remove(listener);
    }

    public void publish(TaskEvent event) {
        for (TaskEventListener listener : listeners) {
            try {
                listener.onEvent(event);
            } catch (RuntimeException e) {
                failures.add(listener.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
    }

    public List<String> failures() {
        return List.copyOf(failures);
    }
}
