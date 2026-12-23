package com.tpsd.labs.ch11.template;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import com.tpsd.labs.ch11.domain.TaskStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Template Method: reports")
class TemplateMethodTest {

    private final List<Task> tasks = List.of(
            Task.builder().title("Fix login, again").priority(Priority.HIGH).dueDate(LocalDate.of(2026, 3, 12)).build(),
            Task.builder().title("Write \"docs\"").status(TaskStatus.DONE).build());

    @Test
    void markdownReportShowsOnlyOpenTasks() {
        assertThat(new MarkdownTaskReport().render(tasks)).isEqualTo("""
                | Title | Status | Priority | Due |
                |---|---|---|---|
                | Fix login, again | TODO | HIGH | 2026-03-12 |

                1 open task(s)
                """);
    }

    @Test
    void csvReportShowsAllTasksAndEscapesValues() {
        assertThat(new CsvTaskReport().render(tasks)).isEqualTo("""
                title,status,priority,due
                "Fix login, again",TODO,HIGH,2026-03-12
                "Write ""docs\""",DONE,MEDIUM,
                """);
    }

    @Test
    void aNewReportOnlyFillsInTheSteps() {
        TaskReport titlesOnly = new TaskReport() {
            @Override
            protected String header() {
                return "";
            }

            @Override
            protected String row(Task task) {
                return task.title() + ";";
            }
        };
        assertThat(titlesOnly.render(tasks)).isEqualTo("Fix login, again;Write \"docs\";");
    }
}
