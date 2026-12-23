package com.tpsd.labs.ch02.refactoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Characterization tests: they describe what the code DOES today, not what it should do.
 * The expected values were captured by running the legacy code. If a refactoring makes
 * one of these fail, you changed behavior: undo, or make the change on purpose in a
 * separate commit that the team agrees to.
 *
 * <p>This file is identical in start/ and solution/.
 */
@DisplayName("InvoiceCalculator: current behavior")
class InvoiceCalculatorCharacterizationTest {

    private final InvoiceCalculator calculator = new InvoiceCalculator();

    @Test
    void freePlanIsZeroButStillPrintsATaxLine() {
        assertThat(calculator.generateInvoice("Ada", "FREE", 2, 0, "US", null)).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Free (2 seats) 0.00
                Tax (US 7%) 0.00
                ----------------------------------------
                TOTAL 0.00
                """);
    }

    @Test
    void proPlanChargesPerSeatPlusUsTax() {
        assertThat(calculator.generateInvoice("Ada", "PRO", 3, 0, "US", null)).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Pro (3 seats) 24.00
                Tax (US 7%) 1.68
                ----------------------------------------
                TOTAL 25.68
                """);
    }

    @Test
    void proPlanGetsVolumeDiscountFromTenSeats() {
        assertThat(calculator.generateInvoice("Ada", "PRO", 12, 0, "CA", null)).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Pro (12 seats) 86.40
                Tax (CA 13%) 11.23
                ----------------------------------------
                TOTAL 97.63
                """);
    }

    @Test
    void teamPlanHasFlatPriceForFirstFiveSeats() {
        assertThat(calculator.generateInvoice("Ada", "TEAM", 4, 0, "DE", null)).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Team (4 seats) 49.00
                Tax (DE 19%) 9.31
                ----------------------------------------
                TOTAL 58.31
                """);
    }

    @Test
    void teamPlanWithStorageVolumeDiscountAndWelcomeCoupon() {
        assertThat(calculator.generateInvoice("Ada", "TEAM", 12, 10, "US", "WELCOME10")).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Team (12 seats) 88.20
                Extra storage (10 GB) 2.50
                Discount (WELCOME10) -9.07
                Tax (US 7%) 5.71
                ----------------------------------------
                TOTAL 87.34
                """);
    }

    @Test
    void enterpriseBillsAtLeastTwentySeatsAndIncludesStorage() {
        assertThat(calculator.generateInvoice("Ada", "ENTERPRISE", 5, 100, "FR", null)).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Enterprise (20 seats) 204.00
                Extra storage (100 GB) 0.00
                ----------------------------------------
                TOTAL 204.00
                """);
    }

    @Test
    void studentCouponHalvesProPlan() {
        assertThat(calculator.generateInvoice("Ada", "PRO", 5, 0, "US", "STUDENT50")).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Pro (5 seats) 40.00
                Discount (STUDENT50) -20.00
                Tax (US 7%) 1.40
                ----------------------------------------
                TOTAL 21.40
                """);
    }

    @Test
    void studentCouponIsIgnoredOnOtherPlans() {
        assertThat(calculator.generateInvoice("Ada", "TEAM", 6, 0, "US", "STUDENT50")).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Team (6 seats) 56.00
                Tax (US 7%) 3.92
                ----------------------------------------
                TOTAL 59.92
                """);
    }

    @Test
    void welcomeCouponIsCappedAtTwenty() {
        assertThat(calculator.generateInvoice("Ada", "ENTERPRISE", 30, 0, "CA", "WELCOME10")).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Enterprise (30 seats) 306.00
                Discount (WELCOME10) -20.00
                Tax (CA 13%) 37.18
                ----------------------------------------
                TOTAL 323.18
                """);
    }

    @Test
    void unknownCouponIsSilentlyIgnored() {
        assertThat(calculator.generateInvoice("Ada", "PRO", 2, 4, "DE", "SUMMER99")).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Pro (2 seats) 16.00
                Extra storage (4 GB) 1.00
                Tax (DE 19%) 3.23
                ----------------------------------------
                TOTAL 20.23
                """);
    }

    @Test
    void missingPlanMeansFreeAndSaysOneSeats() {
        // Two quirks pinned on purpose: null means FREE, and the grammar "1 seats".
        assertThat(calculator.generateInvoice("Ada", null, 1, 0, "CA", null)).isEqualTo("""
                INVOICE for Ada
                ----------------------------------------
                Plan: Free (1 seats) 0.00
                Tax (CA 13%) 0.00
                ----------------------------------------
                TOTAL 0.00
                """);
    }

    @Test
    void freePlanRejectsMoreThanThreeSeats() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> calculator.generateInvoice("Ada", "FREE", 4, 0, "US", null))
                .withMessage("Free plan allows at most 3 seats");
    }

    @Test
    void freePlanRejectsExtraStorage() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> calculator.calculateTotal("FREE", 1, 5, "US", null))
                .withMessage("Free plan cannot buy extra storage");
    }

    @Test
    void planCodeIsCaseSensitive() {
        // Probably a bug (see the book's best practice on case-insensitive comparison),
        // but customers' data depends on it. Pin it now; fix it later, on purpose.
        assertThatIllegalArgumentException()
                .isThrownBy(() -> calculator.generateInvoice("Ada", "pro", 1, 0, "US", null))
                .withMessage("Unknown plan: pro");
    }

    @ParameterizedTest(name = "{0} x{1}, {2} GB, {3}, coupon {4} -> {5}")
    @CsvSource(nullValues = "null", value = {
            "FREE,       2,   0, US, null,      0.00",
            "PRO,        3,   0, US, null,      25.68",
            "PRO,       12,   0, CA, null,      97.63",
            "TEAM,      12,  10, US, WELCOME10, 87.34",
            "ENTERPRISE, 5, 100, FR, null,      204.00",
            "ENTERPRISE,30,   0, CA, WELCOME10, 323.18",
            "PRO,        5,   0, US, STUDENT50, 21.40",
            "PRO,        2,   4, DE, SUMMER99,  20.23"
    })
    void calculateTotalAgreesWithThePrintedTotal(String plan, int seats, int storageGb, String country,
                                                 String coupon, double expectedTotal) {
        assertThat(calculator.calculateTotal(plan, seats, storageGb, country, coupon)).isEqualTo(expectedTotal);
        assertThat(calculator.generateInvoice("Ada", plan, seats, storageGb, country, coupon))
                .endsWith("TOTAL " + String.format(java.util.Locale.US, "%.2f", expectedTotal) + "\n");
    }
}
