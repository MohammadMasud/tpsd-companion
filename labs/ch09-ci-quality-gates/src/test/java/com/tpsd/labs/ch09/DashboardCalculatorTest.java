package com.tpsd.labs.ch09;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.tpsd.labs.ch09.DashboardCalculator.Dashboard;
import com.tpsd.labs.ch09.DashboardCalculator.TaskRow;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("DashboardCalculator")
class DashboardCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private final DashboardCalculator calculator = new DashboardCalculator();

    @Test
    void countsStatusesOverdueAndCompletion() {
        Dashboard dashboard = calculator.calculate(List.of(
                new TaskRow("TODO", TODAY.minusDays(1)),
                new TaskRow("IN_PROGRESS", TODAY),
                new TaskRow("DONE", TODAY.minusDays(3)),
                new TaskRow("DONE", null)), TODAY);
        assertThat(dashboard).isEqualTo(new Dashboard(1, 1, 2, 1, 50));
    }

    @Test
    void emptyListDoesNotDivideByZero() {
        assertThat(calculator.calculate(List.of(), TODAY)).isEqualTo(new Dashboard(0, 0, 0, 0, 0));
    }

    @Test
    void completionIsRoundedDown() {
        assertThat(DashboardCalculator.completionPercent(2, 3)).isEqualTo(66);
    }

    @Test
    void unknownStatusIsAnError() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> calculator.calculate(List.of(new TaskRow("BLOCKED", null)), TODAY));
    }
}
