package com.tpsd.labs.ch11.adapter;

import com.tpsd.labs.ch11.domain.Task;
import java.util.Optional;

/** The interface OUR code wants: "put this task's deadline in the calendar". */
public interface CalendarPort {

    /** Returns the calendar's entry id, or empty if the task has no due date. */
    Optional<String> addDeadline(Task task);
}
