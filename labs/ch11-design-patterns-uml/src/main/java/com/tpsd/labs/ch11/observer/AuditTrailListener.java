package com.tpsd.labs.ch11.observer;

import java.util.ArrayList;
import java.util.List;

/** Keeps a human-readable history of every event. */
public final class AuditTrailListener implements TaskEventListener {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void onEvent(TaskEvent event) {
        String entry = switch (event) {
            case TaskEvent.TaskCreated created -> "#" + created.taskId() + " created: " + created.title();
            case TaskEvent.TaskStatusChanged changed ->
                    "#" + changed.taskId() + " " + changed.from() + " -> " + changed.to();
        };
        entries.add(entry);
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}
