package com.tpsd.taskmanager.task.service;

import com.tpsd.taskmanager.common.error.BadRequestException;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Sort;

/**
 * Parses the {@code sort} query parameter (FR-4): {@code field,direction}, where field is
 * {@code dueDate} or {@code createdAt} and direction is {@code asc} or {@code desc}.
 * The default is {@code createdAt,desc}. Tasks without a due date are always listed last.
 */
public final class TaskSort {

    public static final Sort DEFAULT = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private static final Map<String, String> ALLOWED_FIELDS = Map.of(
            "duedate", "dueDate",
            "createdat", "createdAt");

    private TaskSort() {
    }

    public static Sort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT;
        }
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw invalid(raw);
        }
        String field = ALLOWED_FIELDS.get(parts[0].trim().toLowerCase(Locale.ROOT));
        if (field == null) {
            throw invalid(raw);
        }
        Sort.Direction direction = parts.length == 2 ? parseDirection(parts[1], raw) : Sort.Direction.ASC;

        Sort.Order primary = new Sort.Order(direction, field);
        if ("dueDate".equals(field)) {
            primary = primary.nullsLast();
        }
        // Tie-breaker keeps the order stable between requests.
        return Sort.by(primary, new Sort.Order(direction, "id"));
    }

    private static Sort.Direction parseDirection(String value, String raw) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw invalid(raw);
        };
    }

    private static BadRequestException invalid(String raw) {
        return new BadRequestException(
                "Invalid sort '%s'. Use field,direction with field in dueDate|createdAt and direction in asc|desc"
                        .formatted(raw));
    }
}
