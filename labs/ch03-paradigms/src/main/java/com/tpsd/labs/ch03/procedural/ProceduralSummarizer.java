package com.tpsd.labs.ch03.procedural;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskSummarizer;
import com.tpsd.labs.ch03.common.TaskSummary;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Adapter that lets the contract tests call the procedural code through {@link TaskSummarizer}. */
public final class ProceduralSummarizer implements TaskSummarizer {

    @Override
    public TaskSummary summarize(List<TaskRecord> tasks, LocalDate today) {
        TaskRecord[] array = tasks.toArray(new TaskRecord[0]);
        int[] counts = ProceduralTaskReport.countByStatus(array);
        String[] overdue = ProceduralTaskReport.overdueTitles(array, today);
        String[] sorted = ProceduralTaskReport.sortedTitles(array);
        return new TaskSummary(
                counts[ProceduralTaskReport.TODO],
                counts[ProceduralTaskReport.IN_PROGRESS],
                counts[ProceduralTaskReport.DONE],
                Arrays.asList(overdue),
                Arrays.asList(sorted));
    }
}
