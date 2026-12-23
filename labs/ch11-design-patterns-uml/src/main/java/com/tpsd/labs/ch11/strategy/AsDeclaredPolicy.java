package com.tpsd.labs.ch11.strategy;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import java.time.LocalDate;

/** Trust the priority the user picked. */
public final class AsDeclaredPolicy implements PriorityPolicy {

    @Override
    public Priority assess(Task task, LocalDate today) {
        return task.priority();
    }
}
