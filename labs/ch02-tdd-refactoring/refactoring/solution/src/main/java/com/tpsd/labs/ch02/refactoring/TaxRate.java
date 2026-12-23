package com.tpsd.labs.ch02.refactoring;

import java.util.Objects;

/** Sales tax by country. Countries not listed pay no tax (legacy behavior). */
enum TaxRate {
    US(7),
    CA(13),
    DE(19),
    NONE(0);

    private final int percent;

    TaxRate(int percent) {
        this.percent = percent;
    }

    Money taxOn(Money amount) {
        return amount.percent(percent);
    }

    String label() {
        return "Tax (" + name() + " " + percent + "%)";
    }

    static TaxRate forCountry(String countryCode) {
        Objects.requireNonNull(countryCode, "countryCode");
        for (TaxRate rate : values()) {
            if (rate != NONE && rate.name().equals(countryCode)) {
                return rate;
            }
        }
        return NONE;
    }
}
