package com.tpsd.labs.ch09;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Validates a new task against the capstone spec (FR-3). Returns every problem at once
 * instead of stopping at the first, so a client can show all field errors together.
 */
public final class TaskValidator {

    static final Set<String> STATUSES = Set.of("TODO", "IN_PROGRESS", "DONE");

    private final AppConfig config;
    private final Clock clock;

    public TaskValidator(AppConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
    }

    public List<String> validate(TaskInput input) {
        List<String> errors = new ArrayList<>();
        if (input == null) {
            errors.add("body: is required");
            return errors;
        }
        validateTitle(input.title(), errors);
        validateDescription(input.description(), errors);
        validateStatus(input.status(), errors);
        validateDueDate(input.dueDate(), errors);
        return errors;
    }

    public boolean isValid(TaskInput input) {
        return validate(input).isEmpty();
    }

    /** Status is compared case-insensitively (book, Chapter 2, best practice #9). */
    public String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "TODO";
        }
        return status.strip().toUpperCase(Locale.ROOT);
    }

    private void validateTitle(String title, List<String> errors) {
        if (title == null || title.isBlank()) {
            errors.add("title: is required");
        } else if (title.strip().length() > config.maxTitleLength()) {
            errors.add("title: must be at most " + config.maxTitleLength() + " characters");
        }
    }

    private void validateDescription(String description, List<String> errors) {
        if (description != null && description.length() > config.maxDescriptionLength()) {
            errors.add("description: must be at most " + config.maxDescriptionLength() + " characters");
        }
    }

    private void validateStatus(String status, List<String> errors) {
        if (!STATUSES.contains(normalizeStatus(status))) {
            errors.add("status: must be one of TODO, IN_PROGRESS, DONE");
        }
    }

    private void validateDueDate(LocalDate dueDate, List<String> errors) {
        if (dueDate == null) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        if (!config.allowPastDueDates() && dueDate.isBefore(today)) {
            errors.add("dueDate: must not be in the past");
        }
        if (dueDate.isAfter(today.plusYears(config.maxYearsAhead()))) {
            errors.add("dueDate: must be within " + config.maxYearsAhead() + " years");
        }
    }
}
