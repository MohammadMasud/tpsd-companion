package com.tpsd.labs.ch11.factory;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import com.tpsd.labs.ch11.domain.TaskStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Factory: tasks by type")
class TaskFactoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private final TaskFactory factory = new TaskFactory();

    @Test
    void bugIsHighPriorityAndDueInTwoDays() {
        Task bug = factory.create(TaskType.BUG, "Login fails", TODAY);
        assertThat(bug.priority()).isEqualTo(Priority.HIGH);
        assertThat(bug.dueDate()).contains(TODAY.plusDays(2));
        assertThat(bug.tags()).containsExactly("bug");
        assertThat(bug.status()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void featureIsDueInTwoWeeks() {
        Task feature = factory.create(TaskType.FEATURE, "Dark mode", TODAY);
        assertThat(feature.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(feature.dueDate()).contains(TODAY.plusDays(14));
    }

    @Test
    void choreHasNoDeadline() {
        Task chore = factory.create(TaskType.CHORE, "Update dependencies", TODAY);
        assertThat(chore.priority()).isEqualTo(Priority.LOW);
        assertThat(chore.dueDate()).isEmpty();
    }
}
