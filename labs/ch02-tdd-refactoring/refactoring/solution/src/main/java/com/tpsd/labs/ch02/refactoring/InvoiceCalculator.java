package com.tpsd.labs.ch02.refactoring;

import java.util.ArrayList;
import java.util.List;

/**
 * Calculates the monthly invoice for a Task Manager subscription (refactored).
 *
 * <p>The public methods keep the legacy signatures, so every caller and every
 * characterization test still works. Inside, one {@link #calculate} method does the
 * work once (smell removed: duplicated code), as a short sequence of named steps
 * (smell removed: long method).
 */
public class InvoiceCalculator {

    public String generateInvoice(String customerName, String planType, int seats, int extraStorageGb,
                                  String countryCode, String couponCode) {
        return calculate(customerName, planType, seats, extraStorageGb, countryCode, couponCode).render();
    }

    public double calculateTotal(String planType, int seats, int extraStorageGb, String countryCode,
                                 String couponCode) {
        return calculate(null, planType, seats, extraStorageGb, countryCode, couponCode)
                .total().roundedToCents().amount().doubleValue();
    }

    public Invoice calculate(String customerName, String planType, int seats, int extraStorageGb,
                             String countryCode, String couponCode) {
        Plan plan = Plan.fromCode(planType);
        List<Invoice.Line> lines = new ArrayList<>();

        Money base = plan.basePrice(seats);
        lines.add(new Invoice.Line(planLabel(plan, seats), base, false));

        Money storage = storageCharge(plan, extraStorageGb, lines);
        Money subtotal = base.plus(storage);

        Money discount = Coupon.fromCode(couponCode).discount(plan, subtotal);
        if (discount.isPositive()) {
            lines.add(new Invoice.Line("Discount (" + couponCode + ")", discount, true));
        }
        Money taxable = subtotal.minus(discount);

        TaxRate taxRate = TaxRate.forCountry(countryCode);
        Money tax = taxRate.taxOn(taxable);
        if (taxRate != TaxRate.NONE) {
            lines.add(new Invoice.Line(taxRate.label(), tax, false));
        }

        return new Invoice(customerName, lines, taxable.plus(tax));
    }

    private static String planLabel(Plan plan, int seats) {
        return "Plan: " + plan.displayName() + " (" + plan.billableSeats(seats) + " seats)";
    }

    private static Money storageCharge(Plan plan, int extraStorageGb, List<Invoice.Line> lines) {
        if (extraStorageGb <= 0) {
            return Money.ZERO;
        }
        if (!plan.allowsExtraStorage()) {
            throw new IllegalArgumentException("Free plan cannot buy extra storage");
        }
        Money storage = plan.storagePrice(extraStorageGb);
        lines.add(new Invoice.Line("Extra storage (" + extraStorageGb + " GB)", storage, false));
        return storage;
    }
}
