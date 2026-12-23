package com.tpsd.labs.ch11.template;

import com.tpsd.labs.ch11.domain.Task;
import java.util.List;

/**
 * TEMPLATE METHOD: {@link #render(List)} fixes the algorithm (header, one row per
 * included task, footer) and is {@code final}. Subclasses fill in the steps. Compare it
 * with Strategy: Template Method varies the steps by <i>inheritance</i>, while Strategy
 * varies a whole algorithm by <i>composition</i>.
 */
public abstract class TaskReport {

    public final String render(List<Task> tasks) {
        StringBuilder out = new StringBuilder(header());
        int count = 0;
        for (Task task : tasks) {
            if (include(task)) {
                out.append(row(task));
                count++;
            }
        }
        return out.append(footer(count)).toString();
    }

    protected abstract String header();

    protected abstract String row(Task task);

    /** A hook: subclasses MAY override it. By default every task is included. */
    protected boolean include(Task task) {
        return true;
    }

    protected String footer(int count) {
        return "";
    }
}
