package com.tpsd.labs.ch11.observer;

/** OBSERVER: anything that wants to react to task events implements this one method. */
@FunctionalInterface
public interface TaskEventListener {

    void onEvent(TaskEvent event);
}
