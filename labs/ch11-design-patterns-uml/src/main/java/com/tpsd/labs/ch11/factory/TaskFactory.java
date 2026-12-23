package com.tpsd.labs.ch11.factory;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import java.time.LocalDate;

/**
 * FACTORY: one place that knows how each kind of task is set up. Callers say
 * <i>what</i> they want ("a bug called X") and never repeat the defaults (priority, due
 * date, tags) for that kind.
 *
 * <p>This is a "simple factory" (a creation method). The book's Chapter 11 example is the
 * <i>Abstract Factory</i> ({@code CarFactory} with {@code EconomyCarFactory} and
 * {@code LuxuryCarFactory}): a family of factories behind an interface. The lab README
 * has an exercise to turn this class into that shape and to discuss when the extra
 * indirection is worth it.
 */
public final class TaskFactory {

    public Task create(TaskType type, String title, LocalDate today) {
        Task.Builder builder = Task.builder().title(title).tag(type.name().toLowerCase());
        return switch (type) {
            case BUG -> builder.priority(Priority.HIGH).dueDate(today.plusDays(2)).build();
            case FEATURE -> builder.priority(Priority.MEDIUM).dueDate(today.plusDays(14)).build();
            case CHORE -> builder.priority(Priority.LOW).build();
        };
    }
}
