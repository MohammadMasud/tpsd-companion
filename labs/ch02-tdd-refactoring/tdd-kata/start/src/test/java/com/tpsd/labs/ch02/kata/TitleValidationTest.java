package com.tpsd.labs.ch02.kata;

import static com.tpsd.labs.ch02.kata.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Iteration 3. Rule (capstone FR-3): title is required, 1-120 characters, stored trimmed. */
@Tag("kata")
@DisplayName("Rule 3: a task always has a valid title")
class TitleValidationTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsMissingOrBlankTitle(String title) {
        assertThatIllegalArgumentException().isThrownBy(() -> todo(title, Priority.LOW, null));
    }

    @Test
    void acceptsTitleOf120Characters() {
        String title = "a".repeat(120);
        assertThat(todo(title, Priority.LOW, null).title()).hasSize(120);
    }

    @Test
    void rejectsTitleLongerThan120Characters() {
        assertThatIllegalArgumentException().isThrownBy(() -> todo("a".repeat(121), Priority.LOW, null));
    }

    @Test
    void storesTitleTrimmed() {
        assertThat(todo("  Write tests  ", Priority.LOW, null).title()).isEqualTo("Write tests");
    }

    @Test
    void requiresStatusAndPriority() {
        assertThatNullPointerException().isThrownBy(() -> task("Write tests", null, Priority.LOW, null));
        assertThatNullPointerException().isThrownBy(() -> task("Write tests", TaskStatus.TODO, null, null));
    }
}
