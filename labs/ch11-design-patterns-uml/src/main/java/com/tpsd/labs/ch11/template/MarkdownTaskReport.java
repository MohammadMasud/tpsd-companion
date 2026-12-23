package com.tpsd.labs.ch11.template;

import com.tpsd.labs.ch11.domain.Task;
import com.tpsd.labs.ch11.domain.TaskStatus;

/** A Markdown table of open tasks, for pasting into a pull request or a stand-up note. */
public final class MarkdownTaskReport extends TaskReport {

    @Override
    protected String header() {
        return "| Title | Status | Priority | Due |\n|---|---|---|---|\n";
    }

    @Override
    protected String row(Task task) {
        String due = task.dueDate().map(Object::toString).orElse("-");
        return "| " + task.title().replace("|", "\\|") + " | " + task.status() + " | " + task.priority() + " | " + due + " |\n";
    }

    @Override
    protected boolean include(Task task) {
        return task.status() != TaskStatus.DONE;
    }

    @Override
    protected String footer(int count) {
        return "\n" + count + " open task(s)\n";
    }
}
