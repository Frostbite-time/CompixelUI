package dev.compixel.slots;

/**
 * Formats a numeric slot count. The caller decides whether to show a count of one, so the same
 * formatter can serve ordinary stacks, drag previews and custom resources.
 */
@FunctionalInterface
public interface SlotAmountFormatter {
    /** Decimal units from K to E. Truncates to one decimal below ten units, then to whole units. */
    SlotAmountFormatter Default = SlotAmountFormatter::abbreviate;

    /** Full decimal digits without grouping or abbreviations. */
    SlotAmountFormatter Plain = Long::toString;

    String format(long amount);

    private static String abbreviate(long amount) {
        if (amount < 1_000) return Long.toString(amount);
        // Keep the last group of three digits for the fractional part. No floating-point
        // rounding at unit boundaries and no multiplication that could overflow a long.
        int unit = 0;
        while (amount >= 1_000_000) {
            amount /= 1_000;
            unit++;
        }
        char suffix = "KMGTPE".charAt(unit);
        long whole = amount / 1_000;
        long tenth = amount / 100 % 10;
        if (whole < 10 && tenth != 0) return whole + "." + tenth + suffix;
        return Long.toString(whole) + suffix;
    }
}
