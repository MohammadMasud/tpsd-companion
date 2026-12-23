package com.tpsd.labs.ch02.refactoring;

import java.util.List;

/** The result of a calculation: what to bill and how to show it. */
public record Invoice(String customerName, List<Line> lines, Money total) {

    private static final String RULE = "----------------------------------------\n";

    public Invoice {
        lines = List.copyOf(lines);
    }

    /** One printed line. A credit (a discount) is shown with a minus sign. */
    public record Line(String label, Money amount, boolean credit) {

        String render() {
            return label + " " + (credit ? "-" : "") + amount.format();
        }
    }

    public String render() {
        StringBuilder text = new StringBuilder();
        text.append("INVOICE for ").append(customerName).append('\n').append(RULE);
        for (Line line : lines) {
            text.append(line.render()).append('\n');
        }
        text.append(RULE).append("TOTAL ").append(total.format()).append('\n');
        return text.toString();
    }
}
