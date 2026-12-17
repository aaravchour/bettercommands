package com.ravistarr.bettercommands.attribute;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AttributeRangeTest {
    private static final AttributeRange VANILLA_HEALTH = new AttributeRange(1, 1024);
    private static final AttributeRange HEALTH_CEILING = new AttributeRange(1, 1.0E9);

    @Test
    void requestedRangeIsUsedWhenInsideCeiling() {
        AttributeRange range = AttributeRange.resolve(VANILLA_HEALTH, new AttributeRange(1, 5000), HEALTH_CEILING, 20);
        assertEquals(new AttributeRange(1, 5000), range);
    }

    @Test
    void requestedRangeIsClampedToCeiling() {
        AttributeRange range = AttributeRange.resolve(VANILLA_HEALTH, new AttributeRange(-50, 1.0E12), HEALTH_CEILING, 20);
        assertEquals(new AttributeRange(1, 1.0E9), range);
    }

    @Test
    void missingBoundsFallBackToVanilla() {
        AttributeRange range = AttributeRange.resolve(VANILLA_HEALTH, new AttributeRange(Double.NaN, 4096), HEALTH_CEILING, 20);
        assertEquals(new AttributeRange(1, 4096), range);
    }

    @Test
    void defaultValueAlwaysStaysInRange() {
        AttributeRange range = AttributeRange.resolve(VANILLA_HEALTH, new AttributeRange(50, 10), HEALTH_CEILING, 20);
        assertEquals(new AttributeRange(20, 20), range);
    }

    @Test
    void clampTreatsNaNAsMinimum() {
        AttributeRange range = new AttributeRange(0.01, 64);
        assertEquals(0.01, range.clamp(Double.NaN));
        assertEquals(64, range.clamp(1000));
        assertEquals(0.01, range.clamp(0.0001));
        assertEquals(3.5, range.clamp(3.5));
    }
}
