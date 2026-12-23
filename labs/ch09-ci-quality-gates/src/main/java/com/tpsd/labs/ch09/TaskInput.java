package com.tpsd.labs.ch09;

import java.time.LocalDate;

/** What a client sends to create a task (mirrors the capstone's TaskRequest). Any field may be missing. */
public record TaskInput(String title, String description, String status, LocalDate dueDate) {
}
