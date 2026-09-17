package com.ravistarr.bettereffectcommand.util;

import com.ravistarr.bettereffectcommand.config.NumeralStyle;

public final class NumeralFormatter {
    private static final int MAX_ROMAN = 3_999;
    private static final int[] VALUES = {1_000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

    private NumeralFormatter() {
    }

    public static String formatLevel(long level, NumeralStyle style) {
        if (style == NumeralStyle.ARABIC || level < 1 || level > MAX_ROMAN) {
            return Long.toString(level);
        }
        return toRoman((int) level);
    }

    static String toRoman(int value) {
        StringBuilder result = new StringBuilder();
        int remaining = value;
        for (int index = 0; index < VALUES.length; index++) {
            while (remaining >= VALUES[index]) {
                result.append(SYMBOLS[index]);
                remaining -= VALUES[index];
            }
        }
        return result.toString();
    }
}

