package com.tpsd.labs.ch03.oop;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskSummarizer;
import com.tpsd.labs.ch03.common.TaskSummary;
import java.time.LocalDate;
import java.util.List;

/** Adapter: turns rows into domain objects, then asks the aggregate for its summary. */
public final class OopSummarizer implements TaskSummarizer {

    @Override
    public TaskSummary summarize(List<TaskRecord> tasks, LocalDate today) {
        TaskList list = new TaskList();
        for (TaskRecord row : tasks) {
            list.add(Task.from(row));
        }
        return list.summarize(today);
    }
}
