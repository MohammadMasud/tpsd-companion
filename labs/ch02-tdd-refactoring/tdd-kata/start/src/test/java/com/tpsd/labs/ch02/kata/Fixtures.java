package com.tpsd.labs.ch02.kata;

import java.time.LocalDate;

/** Dates and builders shared by the kata tests. March 2026: the 2nd is a Monday. */
final class Fixtures {

    static final LocalDate MON = LocalDate.of(2026, 3, 2);
    static final LocalDate TUE = LocalDate.of(2026, 3, 3);
    static final LocalDate WED = LocalDate.of(2026, 3, 4);
    static final LocalDate THU = LocalDate.of(2026, 3, 5);
    static final LocalDate FRI = LocalDate.of(2026, 3, 6);
    static final LocalDate SAT = LocalDate.of(2026, 3, 7);
    static final LocalDate SUN = LocalDate.of(2026, 3, 8);
    static final LocalDate NEXT_MON = LocalDate.of(2026, 3, 9);
    static final LocalDate NEXT_TUE = LocalDate.of(2026, 3, 10);

    private Fixtures() {
    }

    static Task task(String title, TaskStatus status, Priority priority, LocalDate dueDate) {
        return new Task(title, status, priority, dueDate);
    }

    static Task todo(String title, Priority priority, LocalDate dueDate) {
        return task(title, TaskStatus.TODO, priority, dueDate);
    }
}
