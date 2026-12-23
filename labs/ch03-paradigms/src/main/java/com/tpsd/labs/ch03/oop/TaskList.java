package com.tpsd.labs.ch03.oop;

import com.tpsd.labs.ch03.common.TaskStatus;
import com.tpsd.labs.ch03.common.TaskSummary;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * An aggregate that owns its tasks and answers questions about them. Callers can't
 * reach in and change the internal list: {@link #tasks()} returns a read-only view.
 */
public class TaskList {

    private final List<Task> tasks = new ArrayList<>();

    public void add(Task task) {
        tasks.add(task);
    }

    public List<Task> tasks() {
        return Collections.unmodifiableList(tasks);
    }

    public long count(TaskStatus status) {
        long count = 0;
        for (Task task : tasks) {
            if (task.status() == status) {
                count++;
            }
        }
        return count;
    }

    public List<Task> overdueOn(LocalDate today) {
        List<Task> overdue = new ArrayList<>();
        for (Task task : tasks) {
            if (task.isOverdueOn(today)) {
                overdue.add(task);
            }
        }
        overdue.sort(new ByDueDateThenTitle());
        return overdue;
    }

    public List<String> titlesSorted() {
        List<String> titles = new ArrayList<>();
        for (Task task : tasks) {
            titles.add(task.title());
        }
        titles.sort(TitleOrder.INSTANCE);
        return titles;
    }

    public TaskSummary summarize(LocalDate today) {
        List<String> overdueTitles = new ArrayList<>();
        for (Task task : overdueOn(today)) {
            overdueTitles.add(task.title());
        }
        return new TaskSummary(count(TaskStatus.TODO), count(TaskStatus.IN_PROGRESS), count(TaskStatus.DONE),
                overdueTitles, titlesSorted());
    }

    /** Overdue tasks always have a due date, so {@code orElseThrow} is safe here. */
    private static final class ByDueDateThenTitle implements Comparator<Task> {
        @Override
        public int compare(Task a, Task b) {
            int byDate = a.dueDate().orElseThrow().compareTo(b.dueDate().orElseThrow());
            return byDate != 0 ? byDate : TitleOrder.INSTANCE.compare(a.title(), b.title());
        }
    }

    private enum TitleOrder implements Comparator<String> {
        INSTANCE;

        @Override
        public int compare(String a, String b) {
            int ignoringCase = a.compareToIgnoreCase(b);
            return ignoringCase != 0 ? ignoringCase : a.compareTo(b);
        }
    }
}
