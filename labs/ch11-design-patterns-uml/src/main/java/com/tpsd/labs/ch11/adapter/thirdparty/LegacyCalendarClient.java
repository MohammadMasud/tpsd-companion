package com.tpsd.labs.ch11.adapter.thirdparty;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pretend this is a vendor SDK that we cannot change. Its API does not fit our domain:
 * dates as "yyyyMMdd" strings, integer colour codes, numeric ids.
 */
public class LegacyCalendarClient {

    public static final int COLOR_GREY = 0;
    public static final int COLOR_BLUE = 1;
    public static final int COLOR_ORANGE = 2;
    public static final int COLOR_RED = 3;

    private final Map<Integer, String> entries = new LinkedHashMap<>();
    private int nextId = 1000;

    public int createEntry(String yyyymmdd, String subject, int colorCode) {
        if (yyyymmdd == null || !yyyymmdd.matches("\\d{8}")) {
            throw new IllegalArgumentException("date must be yyyyMMdd");
        }
        int id = nextId++;
        entries.put(id, yyyymmdd + "|" + subject + "|" + colorCode);
        return id;
    }

    public Map<Integer, String> entries() {
        return Map.copyOf(entries);
    }
}
