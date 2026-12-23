package com.tpsd.labs.ch03.oop;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskStatus;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * OBJECT-ORIENTED style: data and behavior live together.
 *
 * <p>Encapsulation: the fields are private and there are no setters. The only way to
 * change a task's status is through a behavior method ({@link #start()},
 * {@link #complete()}, {@link #reopen()}), and the state object decides whether that
 * transition is allowed.
 */
public class Task {

    private final String title;
    private final LocalDate dueDate;
    private TaskState state;

    public Task(String title, LocalDate dueDate) {
        this(title, dueDate, TaskState.TODO);
    }

    private Task(String title, LocalDate dueDate, TaskState state) {
        this.title = Objects.requireNonNull(title, "title");
        this.dueDate = dueDate;
        this.state = state;
    }

    public static Task from(TaskRecord row) {
        return new Task(row.title(), row.dueDate(), TaskState.of(row.status()));
    }

    public void start() {
        state = state.start();
    }

    public void complete() {
        state = state.complete();
    }

    public void reopen() {
        state = state.reopen();
    }

    public boolean isOverdueOn(LocalDate today) {
        return state.isOpen() && dueDate != null && dueDate.isBefore(today);
    }

    public String title() {
        return title;
    }

    public TaskStatus status() {
        return state.status();
    }

    public Optional<LocalDate> dueDate() {
        return Optional.ofNullable(dueDate);
    }
}
