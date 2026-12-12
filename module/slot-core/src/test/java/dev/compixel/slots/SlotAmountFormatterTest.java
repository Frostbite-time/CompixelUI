package dev.compixel.slots;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SlotAmountFormatterTest {
    @Test
    void leavesSmallCountsAndSingleItemVisibilityToTheCaller() {
        for (long amount : new long[] {0, 1, 2, 64, 999}) {
            assertEquals(Long.toString(amount), SlotAmountFormatter.Default.format(amount));
        }
    }

    @Test
    void truncatesWithoutTrailingZerosOrRoundingIntoTheNextUnit() {
        var formatter = SlotAmountFormatter.Default;
        assertEquals("1K", formatter.format(1_099));
        assertEquals("1.1K", formatter.format(1_100));
        assertEquals("1.2K", formatter.format(1_299));
        assertEquals("9.9K", formatter.format(9_999));
        assertEquals("10K", formatter.format(10_000));
        assertEquals("12K", formatter.format(12_999));
        assertEquals("1.2M", formatter.format(1_299_999));
        assertEquals("9.2E", formatter.format(Long.MAX_VALUE));
    }

    @Test
    void switchesOnlyAtExactPowersOfOneThousand() {
        long threshold = 1;
        String previous = "";
        for (String unit : new String[] {"K", "M", "G", "T", "P", "E"}) {
            threshold *= 1_000;
            assertEquals("999" + previous, SlotAmountFormatter.Default.format(threshold - 1));
            assertEquals("1" + unit, SlotAmountFormatter.Default.format(threshold));
            assertEquals("1" + unit, SlotAmountFormatter.Default.format(threshold + 1));
            previous = unit;
        }
    }

    @Test
    void plainAndCustomPoliciesKeepControlOverTheText() {
        assertEquals("9223372036854775807", SlotAmountFormatter.Plain.format(Long.MAX_VALUE));
        SlotAmountFormatter custom = amount -> amount + " mB";
        assertEquals("1200 mB", custom.format(1_200));
    }
}
