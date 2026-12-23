package com.tpsd.labs.ch09;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * EXERCISE 2 in the README: delete (or move away) this file and run `mvn verify`.
 * Coverage drops below 80% and the JaCoCo quality gate fails the build.
 */
@DisplayName("TaskValidator")
class TaskValidatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private final Clock clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC);
    private final TaskValidator validator = new TaskValidator(AppConfig.load(Map.of()), clock);

    @Test
    void acceptsAMinimalValidTask() {
        assertThat(validator.validate(new TaskInput("Write tests", null, null, null))).isEmpty();
        assertThat(validator.isValid(new TaskInput("Write tests", null, "todo", TODAY))).isTrue();
    }

    @Test
    void rejectsMissingBody() {
        assertThat(validator.validate(null)).containsExactly("body: is required");
    }

    @Test
    void reportsEveryProblemAtOnce() {
        TaskInput bad = new TaskInput(" ", "d".repeat(2001), "WAITING", TODAY.minusDays(1));
        assertThat(validator.validate(bad)).containsExactly(
                "title: is required",
                "description: must be at most 2000 characters",
                "status: must be one of TODO, IN_PROGRESS, DONE",
                "dueDate: must not be in the past");
    }

    @Test
    void rejectsTooLongTitle() {
        assertThat(validator.validate(new TaskInput("t".repeat(121), null, null, null)))
                .containsExactly("title: must be at most 120 characters");
    }

    @Test
    void rejectsDueDateTooFarAhead() {
        assertThat(validator.validate(new TaskInput("Plan", null, null, TODAY.plusYears(6))))
                .containsExactly("dueDate: must be within 5 years");
    }

    @Test
    void comparesStatusIgnoringCase() {
        assertThat(validator.normalizeStatus(" in_progress ")).isEqualTo("IN_PROGRESS");
        assertThat(validator.normalizeStatus(null)).isEqualTo("TODO");
        assertThat(validator.normalizeStatus("")).isEqualTo("TODO");
    }

    @Test
    void pastDueDatesCanBeAllowedByConfigurationWithoutRebuilding() {
        AppConfig lenient = AppConfig.load(Map.of("TASKS_ALLOW_PAST_DUE_DATES", "true"));
        TaskValidator importer = new TaskValidator(lenient, clock);
        assertThat(importer.validate(new TaskInput("Imported", null, "DONE", TODAY.minusYears(1)))).isEmpty();
    }
}
