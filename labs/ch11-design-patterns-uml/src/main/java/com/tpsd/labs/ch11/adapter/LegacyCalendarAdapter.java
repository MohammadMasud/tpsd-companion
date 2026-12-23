package com.tpsd.labs.ch11.adapter;

import com.tpsd.labs.ch11.adapter.thirdparty.LegacyCalendarClient;
import com.tpsd.labs.ch11.domain.Task;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * ADAPTER: makes the vendor's {@link LegacyCalendarClient} look like our {@link CalendarPort}.
 * All the translation (date format, priority to colour, id type) lives here, so the rest
 * of the code never imports the vendor SDK. Swapping vendors means writing one new adapter.
 */
public final class LegacyCalendarAdapter implements CalendarPort {

    private static final DateTimeFormatter BASIC = DateTimeFormatter.BASIC_ISO_DATE;

    private final LegacyCalendarClient client;

    public LegacyCalendarAdapter(LegacyCalendarClient client) {
        this.client = client;
    }

    @Override
    public Optional<String> addDeadline(Task task) {
        return task.dueDate().map(due -> {
            int color = switch (task.priority()) {
                case LOW -> LegacyCalendarClient.COLOR_GREY;
                case MEDIUM -> LegacyCalendarClient.COLOR_BLUE;
                case HIGH -> LegacyCalendarClient.COLOR_ORANGE;
                case URGENT -> LegacyCalendarClient.COLOR_RED;
            };
            int id = client.createEntry(due.format(BASIC), "Due: " + task.title(), color);
            return String.valueOf(id);
        });
    }
}
