package com.tpsd.labs.ch02.refactoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Golden master: run the legacy and the refactored calculator side by side over a grid of
 * inputs and compare every result.
 *
 * <p>What it found: the two agree everywhere EXCEPT when an amount lands exactly on half a
 * cent (for example 9.50 + 7% tax = 10.165). The legacy {@code double} arithmetic stores
 * 10.165 as 10.16499999... and rounds down to 10.16; {@code BigDecimal} rounds half up to
 * 10.17. So replacing {@code double} with {@link Money} is not a pure refactoring: it is a
 * (good) behavior change that the hand-picked characterization tests could not see.
 * This test makes that difference explicit and fails on any other difference.
 */
@DisplayName("Golden master: legacy vs refactored")
class GoldenMasterTest {

    private static final String[] PLANS = {"FREE", "PRO", "TEAM", "ENTERPRISE", null, "pro"};
    private static final String[] COUNTRIES = {"US", "CA", "DE", "FR"};
    private static final String[] COUPONS = {null, "", "STUDENT50", "WELCOME10", "BOGUS"};
    private static final BigDecimal ONE_CENT = new BigDecimal("0.01");

    private final LegacyInvoiceCalculator legacy = new LegacyInvoiceCalculator();
    private final InvoiceCalculator refactored = new InvoiceCalculator();

    @Test
    void refactoredCalculatorOnlyDiffersOnHalfCentRounding() {
        int cases = 0;
        List<String> halfCentDifferences = new ArrayList<>();
        for (String plan : PLANS) {
            for (int seats = 0; seats <= 30; seats++) {
                for (int storageGb = 0; storageGb <= 40; storageGb += 2) {
                    for (String country : COUNTRIES) {
                        for (String coupon : COUPONS) {
                            cases++;
                            int s = seats;
                            int gb = storageGb;
                            String oldResult = run(() -> legacy.generateInvoice("Ada", plan, s, gb, country, coupon));
                            String newResult = run(() -> refactored.generateInvoice("Ada", plan, s, gb, country, coupon));
                            if (!oldResult.equals(newResult)) {
                                assertOnlyOneCentApart(oldResult, newResult);
                                assertThat(hasHalfCentAmount(plan, seats, storageGb, country, coupon))
                                        .as("difference without a half-cent amount for %s %d %d %s %s", plan, seats, storageGb, country, coupon)
                                        .isTrue();
                                halfCentDifferences.add(plan + "/" + seats + "/" + storageGb + "/" + country + "/" + coupon);
                            }
                        }
                    }
                }
            }
        }
        System.out.printf("Golden master: %d cases, %d half-cent differences (e.g. %s)%n",
                cases, halfCentDifferences.size(), halfCentDifferences.stream().limit(3).toList());
        assertThat(cases).isGreaterThan(10_000);
    }

    private static String run(java.util.concurrent.Callable<String> call) {
        try {
            return call.call();
        } catch (Exception e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    /** Same lines, same labels; any amount that changed moved by exactly one cent. */
    private static void assertOnlyOneCentApart(String oldInvoice, String newInvoice) {
        String[] oldLines = oldInvoice.split("\n");
        String[] newLines = newInvoice.split("\n");
        assertThat(newLines).hasSameSizeAs(oldLines);
        for (int i = 0; i < oldLines.length; i++) {
            if (oldLines[i].equals(newLines[i])) {
                continue;
            }
            String oldLabel = oldLines[i].substring(0, oldLines[i].lastIndexOf(' '));
            String newLabel = newLines[i].substring(0, newLines[i].lastIndexOf(' '));
            assertThat(newLabel).isEqualTo(oldLabel);
            BigDecimal delta = amountOf(newLines[i]).subtract(amountOf(oldLines[i])).abs();
            assertThat(delta).isEqualByComparingTo(ONE_CENT);
        }
    }

    private static BigDecimal amountOf(String line) {
        return new BigDecimal(line.substring(line.lastIndexOf(' ') + 1));
    }

    /** True when some exact (unrounded) amount on the new invoice ends in exactly half a cent. */
    private boolean hasHalfCentAmount(String plan, int seats, int storageGb, String country, String coupon) {
        Invoice invoice = refactored.calculate("Ada", plan, seats, storageGb, country, coupon);
        List<Money> amounts = new ArrayList<>(invoice.lines().stream().map(Invoice.Line::amount).toList());
        amounts.add(invoice.total());
        return amounts.stream().map(Money::amount).anyMatch(GoldenMasterTest::isHalfCent);
    }

    private static boolean isHalfCent(BigDecimal amount) {
        BigDecimal thousandths = amount.movePointRight(3);
        return thousandths.stripTrailingZeros().scale() <= 0
                && thousandths.remainder(BigDecimal.TEN).abs().compareTo(BigDecimal.valueOf(5)) == 0;
    }
}
