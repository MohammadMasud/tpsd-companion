package com.tpsd.labs.ch02.refactoring;

import java.util.Locale;

/**
 * Calculates the monthly invoice for a Task Manager subscription.
 *
 * <p>LEGACY CODE. It works, customers are billed with it every month, and nobody
 * wants to touch it. Your job is to refactor it without changing what it does.
 * The characterization tests in src/test/java pin the current behavior.
 */
public class InvoiceCalculator {

    public String generateInvoice(String customerName, String planType, int seats, int extraStorageGb,
                                  String countryCode, String couponCode) {
        double total = 0;
        double base = 0;
        String lines = "";
        if (planType == null) {
            planType = "FREE";
        }
        switch (planType) {
            case "FREE":
                if (seats > 3) {
                    throw new IllegalArgumentException("Free plan allows at most 3 seats");
                }
                base = 0;
                lines += "Plan: Free (" + seats + " seats) " + String.format(Locale.US, "%.2f", base) + "\n";
                break;
            case "PRO":
                base = seats * 8.0;
                if (seats >= 10) {
                    base = base - base * 0.1;
                }
                lines += "Plan: Pro (" + seats + " seats) " + String.format(Locale.US, "%.2f", base) + "\n";
                break;
            case "TEAM":
                base = 49.0;
                if (seats > 5) {
                    base = base + (seats - 5) * 7.0;
                }
                if (seats >= 10) {
                    base = base - base * 0.1;
                }
                lines += "Plan: Team (" + seats + " seats) " + String.format(Locale.US, "%.2f", base) + "\n";
                break;
            case "ENTERPRISE":
                if (seats < 20) {
                    seats = 20;
                }
                base = seats * 12.0;
                base = base - base * 0.15;
                lines += "Plan: Enterprise (" + seats + " seats) " + String.format(Locale.US, "%.2f", base) + "\n";
                break;
            default:
                throw new IllegalArgumentException("Unknown plan: " + planType);
        }
        total = total + base;

        double storage = 0;
        if (extraStorageGb > 0) {
            if (planType.equals("FREE")) {
                throw new IllegalArgumentException("Free plan cannot buy extra storage");
            }
            storage = extraStorageGb * 0.25;
            if (planType.equals("ENTERPRISE")) {
                storage = 0;
            }
            lines += "Extra storage (" + extraStorageGb + " GB) " + String.format(Locale.US, "%.2f", storage) + "\n";
        }
        total = total + storage;

        double discount = 0;
        if (couponCode != null && !couponCode.isEmpty()) {
            if (couponCode.equals("STUDENT50")) {
                if (planType.equals("PRO")) {
                    discount = total * 0.5;
                }
            } else if (couponCode.equals("WELCOME10")) {
                discount = total * 0.1;
                if (discount > 20) {
                    discount = 20;
                }
            }
            if (discount > 0) {
                lines += "Discount (" + couponCode + ") -" + String.format(Locale.US, "%.2f", discount) + "\n";
            }
        }
        total = total - discount;

        double tax = 0;
        if (countryCode.equals("US")) {
            tax = total * 0.07;
            lines += "Tax (US 7%) " + String.format(Locale.US, "%.2f", tax) + "\n";
        } else if (countryCode.equals("CA")) {
            tax = total * 0.13;
            lines += "Tax (CA 13%) " + String.format(Locale.US, "%.2f", tax) + "\n";
        } else if (countryCode.equals("DE")) {
            tax = total * 0.19;
            lines += "Tax (DE 19%) " + String.format(Locale.US, "%.2f", tax) + "\n";
        }
        total = total + tax;
        total = Math.round(total * 100) / 100.0;

        String result = "INVOICE for " + customerName + "\n";
        result += "----------------------------------------\n";
        result += lines;
        result += "----------------------------------------\n";
        result += "TOTAL " + String.format(Locale.US, "%.2f", total) + "\n";
        return result;
    }

    // Copied from generateInvoice because the billing job only needs the number.
    public double calculateTotal(String planType, int seats, int extraStorageGb, String countryCode,
                                 String couponCode) {
        double total = 0;
        double base = 0;
        if (planType == null) {
            planType = "FREE";
        }
        switch (planType) {
            case "FREE":
                if (seats > 3) {
                    throw new IllegalArgumentException("Free plan allows at most 3 seats");
                }
                base = 0;
                break;
            case "PRO":
                base = seats * 8.0;
                if (seats >= 10) {
                    base = base - base * 0.1;
                }
                break;
            case "TEAM":
                base = 49.0;
                if (seats > 5) {
                    base = base + (seats - 5) * 7.0;
                }
                if (seats >= 10) {
                    base = base - base * 0.1;
                }
                break;
            case "ENTERPRISE":
                if (seats < 20) {
                    seats = 20;
                }
                base = seats * 12.0;
                base = base - base * 0.15;
                break;
            default:
                throw new IllegalArgumentException("Unknown plan: " + planType);
        }
        total = total + base;
        if (extraStorageGb > 0) {
            if (planType.equals("FREE")) {
                throw new IllegalArgumentException("Free plan cannot buy extra storage");
            }
            if (!planType.equals("ENTERPRISE")) {
                total = total + extraStorageGb * 0.25;
            }
        }
        double discount = 0;
        if (couponCode != null && !couponCode.isEmpty()) {
            if (couponCode.equals("STUDENT50")) {
                if (planType.equals("PRO")) {
                    discount = total * 0.5;
                }
            } else if (couponCode.equals("WELCOME10")) {
                discount = total * 0.1;
                if (discount > 20) {
                    discount = 20;
                }
            }
        }
        total = total - discount;
        if (countryCode.equals("US")) {
            total = total + total * 0.07;
        } else if (countryCode.equals("CA")) {
            total = total + total * 0.13;
        } else if (countryCode.equals("DE")) {
            total = total + total * 0.19;
        }
        return Math.round(total * 100) / 100.0;
    }
}
