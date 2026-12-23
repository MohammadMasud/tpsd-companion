package com.tpsd.labs.ch03.procedural;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch03.common.TaskRecord;
import com.tpsd.labs.ch03.common.TaskStatus;
import com.tpsd.labs.ch03.common.TaskSummarizer;
import com.tpsd.labs.ch03.common.TaskSummarizerContract;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Procedural implementation")
class ProceduralSummarizerTest extends TaskSummarizerContract {

    @Override
    protected TaskSummarizer summarizer() {
        return new ProceduralSummarizer();
    }

    @Test
    void countByStatusReturnsAnArrayIndexedByConstants() {
        int[] counts = ProceduralTaskReport.countByStatus(new TaskRecord[] {
            new TaskRecord("a", TaskStatus.IN_PROGRESS, null),
            new TaskRecord("b", TaskStatus.IN_PROGRESS, null)
        });
        assertThat(counts[ProceduralTaskReport.IN_PROGRESS]).isEqualTo(2);
        assertThat(counts).containsExactly(0, 2, 0);
    }
}
