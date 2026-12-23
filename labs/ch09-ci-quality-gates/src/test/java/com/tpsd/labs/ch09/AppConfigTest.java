package com.tpsd.labs.ch09;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("AppConfig")
class AppConfigTest {

    @Test
    void usesVersionControlledDefaults() {
        AppConfig config = AppConfig.load(Map.of());
        assertThat(config.maxTitleLength()).isEqualTo(120);
        assertThat(config.maxDescriptionLength()).isEqualTo(2000);
        assertThat(config.maxYearsAhead()).isEqualTo(5);
        assertThat(config.allowPastDueDates()).isFalse();
        assertThat(config.databaseUrl()).isEqualTo("jdbc:postgresql://tasks-db:5432/tasks");
    }

    @Test
    void environmentVariablesOverrideDefaults() {
        AppConfig config = AppConfig.load(Map.of(
                "TASKS_MAX_TITLE_LENGTH", " 80 ",
                "TASKS_DATABASE_URL", "jdbc:postgresql://tasks-db.prod.internal:5432/tasks",
                "TASKS_MAX_YEARS_AHEAD", ""));
        assertThat(config.maxTitleLength()).isEqualTo(80);
        assertThat(config.databaseUrl()).contains("prod.internal");
        assertThat(config.maxYearsAhead()).as("blank env var falls back to default").isEqualTo(5);
    }

    @Test
    void badValuesFailFastWithAClearMessage() {
        AppConfig config = AppConfig.load(Map.of("TASKS_MAX_TITLE_LENGTH", "lots"));
        assertThatIllegalStateException().isThrownBy(config::maxTitleLength).withMessageContaining("must be a number");
    }

    @Test
    void missingKeyIsReported() {
        AppConfig empty = new AppConfig(new Properties(), Map.of());
        assertThatIllegalStateException().isThrownBy(empty::databaseUrl).withMessageContaining("tasks.database-url");
    }

    @Test
    void mapsKeysToEnvironmentVariableNames() {
        assertThat(AppConfig.toEnvName("tasks.max-title-length")).isEqualTo("TASKS_MAX_TITLE_LENGTH");
    }

    @Test
    void fromEnvironmentLoadsWithoutError() {
        assertThat(AppConfig.fromEnvironment().maxDescriptionLength()).isPositive();
    }
}
