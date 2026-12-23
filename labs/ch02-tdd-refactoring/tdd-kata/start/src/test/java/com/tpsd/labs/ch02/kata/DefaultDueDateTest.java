package com.tpsd.labs.ch02.kata;

import static com.tpsd.labs.ch02.kata.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Iteration 1. Rule: due date = created date + N business days (URGENT 0, HIGH 1, MEDIUM 3, LOW 5). */
@Tag("kata")
@DisplayName("Rule 1: default due date by priority")
class DefaultDueDateTest {

    private final TaskRules rules = new TaskRules();

    @Test
    void highPriorityIsDueTheNextBusinessDay() {
        assertThat(rules.defaultDueDate(Priority.HIGH, MON)).isEqualTo(TUE);
    }

    @Test
    void highPriorityCreatedOnFridayIsDueOnMonday() {
        assertThat(rules.defaultDueDate(Priority.HIGH, FRI)).isEqualTo(NEXT_MON);
    }

    @Test
    void mediumPriorityIsDueInThreeBusinessDays() {
        assertThat(rules.defaultDueDate(Priority.MEDIUM, MON)).isEqualTo(THU);
    }

    @Test
    void mediumPrioritySkipsTheWeekend() {
        assertThat(rules.defaultDueDate(Priority.MEDIUM, THU)).isEqualTo(NEXT_TUE);
    }

    @Test
    void lowPriorityIsDueInFiveBusinessDays() {
        assertThat(rules.defaultDueDate(Priority.LOW, MON)).isEqualTo(NEXT_MON);
    }

    @Test
    void urgentIsDueTheSameDay() {
        assertThat(rules.defaultDueDate(Priority.URGENT, WED)).isEqualTo(WED);
    }

    @Test
    void urgentCreatedOnTheWeekendIsDueOnMonday() {
        assertThat(rules.defaultDueDate(Priority.URGENT, SAT)).isEqualTo(NEXT_MON);
        assertThat(rules.defaultDueDate(Priority.URGENT, SUN)).isEqualTo(NEXT_MON);
    }

    @Test
    void highPriorityCreatedOnSaturdayIsDueOnMonday() {
        assertThat(rules.defaultDueDate(Priority.HIGH, SAT)).isEqualTo(NEXT_MON);
    }
}
