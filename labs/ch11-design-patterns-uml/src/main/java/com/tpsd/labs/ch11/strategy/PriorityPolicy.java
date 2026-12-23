package com.tpsd.labs.ch11.strategy;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import java.time.LocalDate;

/**
 * STRATEGY again, this time for a business rule: "how urgent is this task today?"
 * Different teams want different rules. Swap the policy, not the code that uses it.
 */
public interface PriorityPolicy {

    Priority assess(Task task, LocalDate today);
}
