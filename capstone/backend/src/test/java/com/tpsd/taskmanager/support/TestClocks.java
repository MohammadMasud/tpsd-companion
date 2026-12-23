package com.tpsd.taskmanager.support;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Deterministic clocks for tests: "now" is 2026-03-10T12:00:00Z, so "today" is 2026-03-10 in UTC. */
public final class TestClocks {

    public static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");
    public static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    public static final Clock FIXED = Clock.fixed(NOW, ZoneOffset.UTC);

    private TestClocks() {
    }
}
