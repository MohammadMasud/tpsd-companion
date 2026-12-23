package com.tpsd.labs.ch03.functional;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskSummarizer;
import com.tpsd.labs.ch03.common.TaskSummary;
import java.time.LocalDate;
import java.util.List;

/** Adapter: the interface method simply delegates to the pure function. */
public final class FunctionalSummarizer implements TaskSummarizer {

    @Override
    public TaskSummary summarize(List<TaskRecord> tasks, LocalDate today) {
        return FunctionalTaskReport.summarize(tasks, today);
    }
}
