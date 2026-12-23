package com.tpsd.labs.ch11.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Builder: Task")
class TaskBuilderTest {

    @Test
    void buildsWithSensibleDefaults() {
        Task task = Task.builder().title("  Write release notes ").build();
        assertThat(task.title()).isEqualTo("Write release notes");
        assertThat(task.status()).isEqualTo(TaskStatus.TODO);
        assertThat(task.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.id()).isEmpty();
        assertThat(task.dueDate()).isEmpty();
    }

    @Test
    void namesEveryOptionalField() {
        Task task = Task.builder()
                .title("Fix login")
                .description("Users get a 500 after password reset")
                .priority(Priority.URGENT)
                .dueDate(LocalDate.of(2026, 3, 10))
                .assignee("sam")
                .tag("bug").tag("auth")
                .build();
        assertThat(task.assignee()).contains("sam");
        assertThat(task.tags()).containsExactlyInAnyOrder("bug", "auth");
    }

    @Test
    void rejectsInvalidTasks() {
        assertThatIllegalArgumentException().isThrownBy(() -> Task.builder().build());
        assertThatIllegalArgumentException().isThrownBy(() -> Task.builder().title("x".repeat(121)).build());
        assertThatIllegalArgumentException()
                .isThrownBy(() -> Task.builder().title("ok").description("d".repeat(2001)).build());
    }

    @Test
    void toBuilderCopiesSoTheOriginalStaysUnchanged() {
        Task original = Task.builder().title("Fix login").tag("bug").build().withId(7);
        Task copy = original.toBuilder().priority(Priority.HIGH).build();
        assertThat(original.priority()).isEqualTo(Priority.MEDIUM);
        assertThat(copy.priority()).isEqualTo(Priority.HIGH);
        assertThat(copy.id()).contains(7L);
        assertThat(copy.tags()).containsExactly("bug");
    }
}
