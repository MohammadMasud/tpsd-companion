package com.tpsd.labs.ch03.oop;

import com.tpsd.labs.ch03.common.TaskStatus;

/**
 * Polymorphism: each state decides for itself whether it is "open" and which
 * transitions it allows. Callers never write {@code if (status == DONE)}. They ask the
 * state. This is the State pattern from Chapter 11, in miniature.
 *
 * <p>Inheritance: an abstract base class with three concrete subclasses, which is the
 * "inheritance using abstract class" from Chapter 3's Java topics list.
 */
public abstract class TaskState {

    public static final TaskState TODO = new Todo();
    public static final TaskState IN_PROGRESS = new InProgress();
    public static final TaskState DONE = new Done();

    public abstract TaskStatus status();

    /** Open tasks can be overdue; finished ones cannot. */
    public abstract boolean isOpen();

    public TaskState start() {
        throw new IllegalStateException("Cannot start a task that is " + status());
    }

    public TaskState complete() {
        return DONE;
    }

    public TaskState reopen() {
        throw new IllegalStateException("Cannot reopen a task that is " + status());
    }

    public static TaskState of(TaskStatus status) {
        return switch (status) {
            case TODO -> TODO;
            case IN_PROGRESS -> IN_PROGRESS;
            case DONE -> DONE;
        };
    }

    private static final class Todo extends TaskState {
        @Override
        public TaskStatus status() {
            return TaskStatus.TODO;
        }

        @Override
        public boolean isOpen() {
            return true;
        }

        @Override
        public TaskState start() {
            return IN_PROGRESS;
        }
    }

    private static final class InProgress extends TaskState {
        @Override
        public TaskStatus status() {
            return TaskStatus.IN_PROGRESS;
        }

        @Override
        public boolean isOpen() {
            return true;
        }
    }

    private static final class Done extends TaskState {
        @Override
        public TaskStatus status() {
            return TaskStatus.DONE;
        }

        @Override
        public boolean isOpen() {
            return false;
        }

        @Override
        public TaskState complete() {
            throw new IllegalStateException("Task is already DONE");
        }

        @Override
        public TaskState reopen() {
            return TODO;
        }
    }
}
