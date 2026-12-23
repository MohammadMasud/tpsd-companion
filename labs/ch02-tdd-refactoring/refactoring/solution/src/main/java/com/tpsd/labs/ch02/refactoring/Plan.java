package com.tpsd.labs.ch02.refactoring;

/**
 * Subscription plans. Each plan prices itself (smell removed: switch on a type code,
 * replaced with polymorphism). The magic numbers of the legacy code are named constants.
 */
public enum Plan {

    FREE("Free") {
        @Override
        Money basePrice(int seats) {
            if (seats > MAX_FREE_SEATS) {
                throw new IllegalArgumentException("Free plan allows at most " + MAX_FREE_SEATS + " seats");
            }
            return Money.ZERO;
        }

        @Override
        boolean allowsExtraStorage() {
            return false;
        }
    },

    PRO("Pro") {
        @Override
        Money basePrice(int seats) {
            return withVolumeDiscount(seats, PRO_PRICE_PER_SEAT.times(seats));
        }
    },

    TEAM("Team") {
        @Override
        Money basePrice(int seats) {
            int extraSeats = Math.max(0, seats - TEAM_INCLUDED_SEATS);
            Money price = TEAM_FLAT_PRICE.plus(TEAM_PRICE_PER_EXTRA_SEAT.times(extraSeats));
            return withVolumeDiscount(seats, price);
        }
    },

    ENTERPRISE("Enterprise") {
        @Override
        int billableSeats(int seats) {
            return Math.max(seats, ENTERPRISE_MIN_SEATS);
        }

        @Override
        Money basePrice(int seats) {
            Money price = ENTERPRISE_PRICE_PER_SEAT.times(billableSeats(seats));
            return price.minus(price.percent(ENTERPRISE_DISCOUNT_PERCENT));
        }

        @Override
        Money storagePrice(int extraStorageGb) {
            return Money.ZERO; // storage is included in Enterprise
        }
    };

    static final int MAX_FREE_SEATS = 3;
    static final Money PRO_PRICE_PER_SEAT = Money.of("8.00");
    static final Money TEAM_FLAT_PRICE = Money.of("49.00");
    static final int TEAM_INCLUDED_SEATS = 5;
    static final Money TEAM_PRICE_PER_EXTRA_SEAT = Money.of("7.00");
    static final int VOLUME_DISCOUNT_MIN_SEATS = 10;
    static final int VOLUME_DISCOUNT_PERCENT = 10;
    static final int ENTERPRISE_MIN_SEATS = 20;
    static final Money ENTERPRISE_PRICE_PER_SEAT = Money.of("12.00");
    static final int ENTERPRISE_DISCOUNT_PERCENT = 15;
    static final Money STORAGE_PRICE_PER_GB = Money.of("0.25");

    private final String displayName;

    Plan(String displayName) {
        this.displayName = displayName;
    }

    String displayName() {
        return displayName;
    }

    abstract Money basePrice(int seats);

    int billableSeats(int seats) {
        return seats;
    }

    boolean allowsExtraStorage() {
        return true;
    }

    Money storagePrice(int extraStorageGb) {
        return STORAGE_PRICE_PER_GB.times(extraStorageGb);
    }

    private static Money withVolumeDiscount(int seats, Money price) {
        return seats >= VOLUME_DISCOUNT_MIN_SEATS ? price.minus(price.percent(VOLUME_DISCOUNT_PERCENT)) : price;
    }

    /**
     * Parses the plan code the way the legacy code did: {@code null} means FREE, and the
     * match is case-sensitive ("pro" is rejected). That case-sensitivity is pinned by a
     * characterization test. Changing it is a behavior change, not a refactoring.
     */
    static Plan fromCode(String code) {
        if (code == null) {
            return FREE;
        }
        for (Plan plan : values()) {
            if (plan.name().equals(code)) {
                return plan;
            }
        }
        throw new IllegalArgumentException("Unknown plan: " + code);
    }
}
