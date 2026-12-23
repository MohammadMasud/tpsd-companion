package com.tpsd.labs.ch03.procedural;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskStatus;
import java.time.LocalDate;

/**
 * STRUCTURED / PROCEDURAL style.
 *
 * <p>The program is a set of procedures (static methods) that work on plain data
 * (arrays). Control flow is sequence, selection (if) and iteration (for), the three
 * building blocks of structured programming. There are no objects with behavior here,
 * and no lambdas: this is roughly how you would write it in C.
 */
public final class ProceduralTaskReport {

    public static final int TODO = 0;
    public static final int IN_PROGRESS = 1;
    public static final int DONE = 2;

    private ProceduralTaskReport() {
    }

    /** Returns {todo, inProgress, done}. */
    public static int[] countByStatus(TaskRecord[] tasks) {
        int[] counts = new int[3];
        for (int i = 0; i < tasks.length; i++) {
            if (tasks[i].status() == TaskStatus.TODO) {
                counts[TODO]++;
            } else if (tasks[i].status() == TaskStatus.IN_PROGRESS) {
                counts[IN_PROGRESS]++;
            } else {
                counts[DONE]++;
            }
        }
        return counts;
    }

    public static boolean isOverdue(TaskRecord task, LocalDate today) {
        return task.status() != TaskStatus.DONE
                && task.dueDate() != null
                && task.dueDate().isBefore(today);
    }

    /** Overdue tasks, ordered by due date, then title ignoring case. */
    public static String[] overdueTitles(TaskRecord[] tasks, LocalDate today) {
        int count = 0;
        for (int i = 0; i < tasks.length; i++) {
            if (isOverdue(tasks[i], today)) {
                count++;
            }
        }
        TaskRecord[] overdue = new TaskRecord[count];
        int next = 0;
        for (int i = 0; i < tasks.length; i++) {
            if (isOverdue(tasks[i], today)) {
                overdue[next] = tasks[i];
                next++;
            }
        }
        // insertion sort by (dueDate, title ignoring case)
        for (int i = 1; i < overdue.length; i++) {
            TaskRecord current = overdue[i];
            int j = i - 1;
            while (j >= 0 && compareByDueDateThenTitle(overdue[j], current) > 0) {
                overdue[j + 1] = overdue[j];
                j--;
            }
            overdue[j + 1] = current;
        }
        String[] titles = new String[overdue.length];
        for (int i = 0; i < overdue.length; i++) {
            titles[i] = overdue[i].title();
        }
        return titles;
    }

    /** All titles, sorted ignoring case. */
    public static String[] sortedTitles(TaskRecord[] tasks) {
        String[] titles = new String[tasks.length];
        for (int i = 0; i < tasks.length; i++) {
            titles[i] = tasks[i].title();
        }
        for (int i = 1; i < titles.length; i++) {
            String current = titles[i];
            int j = i - 1;
            while (j >= 0 && compareTitles(titles[j], current) > 0) {
                titles[j + 1] = titles[j];
                j--;
            }
            titles[j + 1] = current;
        }
        return titles;
    }

    static int compareByDueDateThenTitle(TaskRecord a, TaskRecord b) {
        int byDate = a.dueDate().compareTo(b.dueDate());
        if (byDate != 0) {
            return byDate;
        }
        return compareTitles(a.title(), b.title());
    }

    static int compareTitles(String a, String b) {
        int ignoringCase = a.compareToIgnoreCase(b);
        if (ignoringCase != 0) {
            return ignoringCase;
        }
        return a.compareTo(b);
    }
}
