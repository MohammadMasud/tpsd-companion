package com.tpsd.labs.ch11.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Keeps the code honest against uml/task-status-state.puml. */
@DisplayName("State machine: TaskStatus")
class TaskStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @CsvSource({
            "TODO,        IN_PROGRESS, true",
            "TODO,        DONE,        true",
            "TODO,        TODO,        false",
            "IN_PROGRESS, TODO,        true",
            "IN_PROGRESS, DONE,        true",
            "DONE,        IN_PROGRESS, true",
            "DONE,        TODO,        false",
            "DONE,        DONE,        false"
    })
    void transitionsMatchTheStateDiagram(TaskStatus from, TaskStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @ParameterizedTest
    @CsvSource({"DONE, TODO", "TODO, TODO"})
    void taskRefusesForbiddenTransitions(TaskStatus from, TaskStatus to) {
        Task task = Task.builder().title("t").status(from).build();
        assertThatIllegalStateException().isThrownBy(() -> task.transitionTo(to));
    }
}
