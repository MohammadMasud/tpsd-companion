package com.tpsd.labs.ch11.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import com.tpsd.labs.ch11.adapter.thirdparty.LegacyCalendarClient;
import com.tpsd.labs.ch11.domain.Priority;
import com.tpsd.labs.ch11.domain.Task;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Adapter: vendor calendar")
class AdapterTest {

    private final LegacyCalendarClient vendor = new LegacyCalendarClient();
    private final CalendarPort calendar = new LegacyCalendarAdapter(vendor);

    @Test
    void translatesOurTaskIntoTheVendorsFormat() {
        Task task = Task.builder().title("Ship v1").priority(Priority.URGENT).dueDate(LocalDate.of(2026, 3, 31)).build();

        Optional<String> id = calendar.addDeadline(task);

        assertThat(id).contains("1000");
        assertThat(vendor.entries()).containsEntry(1000, "20260331|Due: Ship v1|" + LegacyCalendarClient.COLOR_RED);
    }

    @Test
    void tasksWithoutDueDateAreNotSentToTheVendor() {
        assertThat(calendar.addDeadline(Task.builder().title("Someday").build())).isEmpty();
        assertThat(vendor.entries()).isEmpty();
    }
}
