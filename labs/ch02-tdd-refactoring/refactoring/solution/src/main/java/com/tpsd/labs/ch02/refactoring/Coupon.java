package com.tpsd.labs.ch02.refactoring;

/** Coupon codes. Unknown codes are ignored, as in the legacy code. */
enum Coupon {

    NONE {
        @Override
        Money discount(Plan plan, Money subtotal) {
            return Money.ZERO;
        }
    },

    /** Half price, Pro plan only. */
    STUDENT50 {
        @Override
        Money discount(Plan plan, Money subtotal) {
            return plan == Plan.PRO ? subtotal.percent(50) : Money.ZERO;
        }
    },

    /** 10% off, capped at 20.00. */
    WELCOME10 {
        @Override
        Money discount(Plan plan, Money subtotal) {
            return subtotal.percent(10).min(WELCOME_CAP);
        }
    };

    private static final Money WELCOME_CAP = Money.of("20.00");

    abstract Money discount(Plan plan, Money subtotal);

    static Coupon fromCode(String code) {
        if (code == null || code.isEmpty()) {
            return NONE;
        }
        for (Coupon coupon : values()) {
            if (coupon != NONE && coupon.name().equals(code)) {
                return coupon;
            }
        }
        return NONE;
    }
}
