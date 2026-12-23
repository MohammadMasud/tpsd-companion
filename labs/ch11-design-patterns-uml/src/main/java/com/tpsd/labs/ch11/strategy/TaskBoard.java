package com.tpsd.labs.ch11.strategy;

import com.tpsd.labs.ch11.domain.Task;
import java.util.List;
import java.util.Objects;

/** The CONTEXT of the Strategy pattern: it delegates sorting to whatever strategy it holds. */
public final class TaskBoard {

    private TaskSortStrategy sortStrategy;

    public TaskBoard(TaskSortStrategy sortStrategy) {
        this.sortStrategy = Objects.requireNonNull(sortStrategy);
    }

    public void setSortStrategy(TaskSortStrategy sortStrategy) {
        this.sortStrategy = Objects.requireNonNull(sortStrategy);
    }

    public List<Task> arrange(List<Task> tasks) {
        return tasks.stream().sorted(sortStrategy.comparator()).toList();
    }
}
