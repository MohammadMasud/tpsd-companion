package com.tpsd.labs.ch02.kata;

/**
 * Priorities, from lowest to highest.
 *
 * <p>Refactor step: the "business days to complete" numbers started life as a switch
 * inside TaskRules. Once the tests were green we moved them here, next to the data
 * they describe, so a new priority cannot be added without deciding its deadline.
 */
public enum Priority {
    LOW(5),
    MEDIUM(3),
    HIGH(1),
    URGENT(0);

    private final int businessDaysToComplete;

    Priority(int businessDaysToComplete) {
        this.businessDaysToComplete = businessDaysToComplete;
    }

    public int businessDaysToComplete() {
        return businessDaysToComplete;
    }

    /** One level up. URGENT is the ceiling. */
    public Priority raise() {
        return this == URGENT ? URGENT : values()[ordinal() + 1];
    }
}
