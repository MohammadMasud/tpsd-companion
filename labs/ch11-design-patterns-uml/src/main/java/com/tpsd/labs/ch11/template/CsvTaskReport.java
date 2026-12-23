package com.tpsd.labs.ch11.template;

import com.tpsd.labs.ch11.domain.Task;

/** CSV export of every task. Values with commas or quotes are quoted (RFC 4180). */
public final class CsvTaskReport extends TaskReport {

    @Override
    protected String header() {
        return "title,status,priority,due\n";
    }

    @Override
    protected String row(Task task) {
        return csv(task.title()) + "," + task.status() + "," + task.priority() + ","
                + task.dueDate().map(Object::toString).orElse("") + "\n";
    }

    private static String csv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
