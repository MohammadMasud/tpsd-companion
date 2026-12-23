package com.tpsd.taskmanager.task.entity;

import com.tpsd.taskmanager.auth.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** A task owned by exactly one user (table {@code tasks}). */
@Entity
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY on purpose: listing tasks must not load the owner row for every task (see debug-labs/02).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Task() {
        // for JPA
    }

    public Task(User user, String title, String description, TaskStatus status, LocalDate dueDate, Instant now) {
        this.user = Objects.requireNonNull(user, "user");
        this.createdAt = now;
        applyChanges(title, description, status, dueDate, now);
    }

    /** Replaces every editable field (PUT semantics, US-5). A null status falls back to {@code TODO}. */
    public void update(String title, String description, TaskStatus status, LocalDate dueDate, Instant now) {
        applyChanges(title, description, status, dueDate, now);
    }

    /**
     * FR-7: a task is overdue when it has a due date before {@code today} and is not {@code DONE}.
     * A task due today is not overdue yet.
     *
     * @param today the current date in the application's time zone
     */
    public boolean isOverdue(LocalDate today) {
        return dueDate != null && status != TaskStatus.DONE && dueDate.isBefore(today);
    }

    private void applyChanges(String title, String description, TaskStatus status, LocalDate dueDate,
                              Instant now) {
        this.title = Objects.requireNonNull(title, "title");
        this.description = description;
        this.status = status != null ? status : TaskStatus.TODO;
        this.dueDate = dueDate;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
