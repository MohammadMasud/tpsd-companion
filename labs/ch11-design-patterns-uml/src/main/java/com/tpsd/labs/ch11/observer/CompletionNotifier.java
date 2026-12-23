package com.tpsd.labs.ch11.observer;

import com.tpsd.labs.ch11.decorator.Notifier;
import com.tpsd.labs.ch11.domain.TaskStatus;

/** Tells the task owner when a task is finished. Ignores every other event. */
public final class CompletionNotifier implements TaskEventListener {

    private final Notifier notifier;
    private final String recipient;

    public CompletionNotifier(Notifier notifier, String recipient) {
        this.notifier = notifier;
        this.recipient = recipient;
    }

    @Override
    public void onEvent(TaskEvent event) {
        if (event instanceof TaskEvent.TaskStatusChanged changed && changed.to() == TaskStatus.DONE) {
            notifier.send(recipient, "Task #" + changed.taskId() + " '" + changed.title() + "' is done");
        }
    }
}
