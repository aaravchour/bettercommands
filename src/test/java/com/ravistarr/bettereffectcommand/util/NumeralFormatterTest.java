package com.ravistarr.bettereffectcommand.util;

import com.ravistarr.bettereffectcommand.config.NumeralStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumeralFormatterTest {
    @Test
    void formatsConventionalRomanValues() {
        assertEquals("I", NumeralFormatter.formatLevel(1, NumeralStyle.ROMAN));
        assertEquals("IV", NumeralFormatter.formatLevel(4, NumeralStyle.ROMAN));
        assertEquals("IX", NumeralFormatter.formatLevel(9, NumeralStyle.ROMAN));
        assertEquals("MCMXCIV", NumeralFormatter.formatLevel(1_994, NumeralStyle.ROMAN));
        assertEquals("MMMCMXCIX", NumeralFormatter.formatLevel(3_999, NumeralStyle.ROMAN));
    }

    @Test
    void fallsBackToArabicOutsideBoundedRomanRange() {
        assertEquals("0", NumeralFormatter.formatLevel(0, NumeralStyle.ROMAN));
        assertEquals("4000", NumeralFormatter.formatLevel(4_000, NumeralStyle.ROMAN));
        assertEquals("2147483648", NumeralFormatter.formatLevel(2_147_483_648L, NumeralStyle.ROMAN));
    }

    @Test
    void honorsArabicSelectionAtEveryLevel() {
        assertEquals("4", NumeralFormatter.formatLevel(4, NumeralStyle.ARABIC));
        assertEquals("2147483648", NumeralFormatter.formatLevel(2_147_483_648L, NumeralStyle.ARABIC));
    }
}

