package com.tpsd.labs.ch11.domain;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * An immutable Task, created with the BUILDER pattern.
 *
 * <p>Why a builder? A task has two required fields (title, status) and several optional
 * ones. A constructor with seven parameters is easy to call in the wrong order
 * ({@code new Task(null, "Fix", null, HIGH, null, ...)}), and telescoping constructors
 * multiply. The builder names every argument and validates everything once, in
 * {@link Builder#build()}, so an invalid Task can never exist.
 */
public final class Task {

    public static final int MAX_TITLE_LENGTH = 120;
    public static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final Long id;
    private final String title;
    private final String description;
    private final TaskStatus status;
    private final Priority priority;
    private final LocalDate dueDate;
    private final String assignee;
    private final Set<String> tags;

    private Task(Builder b) {
        this.id = b.id;
        this.title = b.title;
        this.description = b.description;
        this.status = b.status;
        this.priority = b.priority;
        this.dueDate = b.dueDate;
        this.assignee = b.assignee;
        this.tags = Set.copyOf(b.tags);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** A builder pre-filled with this task's values: the way to "modify" an immutable object. */
    public Builder toBuilder() {
        Builder b = new Builder()
                .title(title).description(description).status(status)
                .priority(priority).dueDate(dueDate).assignee(assignee);
        b.id = id;
        b.tags.addAll(tags);
        return b;
    }

    public Task withId(long newId) {
        Builder b = toBuilder();
        b.id = newId;
        return b.build();
    }

    /** Returns a copy in the new status, or throws if the state machine forbids the move. */
    public Task transitionTo(TaskStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException("Cannot move task from " + status + " to " + next);
        }
        return toBuilder().status(next).build();
    }

    public boolean isOverdueOn(LocalDate today) {
        return status != TaskStatus.DONE && dueDate != null && dueDate.isBefore(today);
    }

    public Optional<Long> id() {
        return Optional.ofNullable(id);
    }

    public String title() {
        return title;
    }

    public Optional<String> description() {
        return Optional.ofNullable(description);
    }

    public TaskStatus status() {
        return status;
    }

    public Priority priority() {
        return priority;
    }

    public Optional<LocalDate> dueDate() {
        return Optional.ofNullable(dueDate);
    }

    public Optional<String> assignee() {
        return Optional.ofNullable(assignee);
    }

    public Set<String> tags() {
        return tags;
    }

    @Override
    public String toString() {
        return "Task[" + (id == null ? "new" : id) + ", " + title + ", " + status + ", " + priority + "]";
    }

    public static final class Builder {

        private Long id;
        private String title;
        private String description;
        private TaskStatus status = TaskStatus.TODO;
        private Priority priority = Priority.MEDIUM;
        private LocalDate dueDate;
        private String assignee;
        private final Set<String> tags = new LinkedHashSet<>();

        private Builder() {
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder status(TaskStatus status) {
            this.status = status;
            return this;
        }

        public Builder priority(Priority priority) {
            this.priority = priority;
            return this;
        }

        public Builder dueDate(LocalDate dueDate) {
            this.dueDate = dueDate;
            return this;
        }

        public Builder assignee(String assignee) {
            this.assignee = assignee;
            return this;
        }

        public Builder tag(String tag) {
            this.tags.add(Objects.requireNonNull(tag, "tag"));
            return this;
        }

        public Task build() {
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("title is required");
            }
            title = title.strip();
            if (title.length() > MAX_TITLE_LENGTH) {
                throw new IllegalArgumentException("title must be at most " + MAX_TITLE_LENGTH + " characters");
            }
            if (description != null && description.length() > MAX_DESCRIPTION_LENGTH) {
                throw new IllegalArgumentException("description must be at most " + MAX_DESCRIPTION_LENGTH + " characters");
            }
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(priority, "priority");
            return new Task(this);
        }
    }
}
