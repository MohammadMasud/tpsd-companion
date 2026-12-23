package com.tpsd.labs.ch02.kata;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** The due-date and priority rules of the Task Manager (reference solution). */
public final class TaskRules {

    public LocalDate defaultDueDate(Priority priority, LocalDate createdOn) {
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(createdOn, "createdOn");
        LocalDate date = createdOn;
        int remaining = priority.businessDaysToComplete();
        while (remaining > 0) {
            date = date.plusDays(1);
            if (isBusinessDay(date)) {
                remaining--;
            }
        }
        return nextBusinessDayFrom(date);
    }

    public boolean isOverdue(Task task, LocalDate today) {
        return !task.isDone() && task.dueDate() != null && task.dueDate().isBefore(today);
    }

    public Priority effectivePriority(Task task, LocalDate today) {
        if (task.isDone() || task.dueDate() == null) {
            return task.priority();
        }
        if (isOverdue(task, today)) {
            return Priority.URGENT;
        }
        boolean dueTodayOrTomorrow = !task.dueDate().isAfter(today.plusDays(1));
        return dueTodayOrTomorrow ? task.priority().raise() : task.priority();
    }

    public List<Task> planForToday(List<Task> tasks, LocalDate today) {
        Comparator<Task> byEffectivePriorityDesc =
                Comparator.comparing((Task t) -> effectivePriority(t, today)).reversed();
        Comparator<Task> byDueDateNoDateLast =
                Comparator.comparing(Task::dueDate, Comparator.nullsLast(Comparator.naturalOrder()));
        Comparator<Task> byTitleIgnoringCase =
                Comparator.comparing(Task::title, String.CASE_INSENSITIVE_ORDER);

        return tasks.stream()
                .filter(task -> !task.isDone())
                .sorted(byEffectivePriorityDesc.thenComparing(byDueDateNoDateLast).thenComparing(byTitleIgnoringCase))
                .toList();
    }

    private static boolean isBusinessDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
    }

    private static LocalDate nextBusinessDayFrom(LocalDate date) {
        LocalDate result = date;
        while (!isBusinessDay(result)) {
            result = result.plusDays(1);
        }
        return result;
    }
}
