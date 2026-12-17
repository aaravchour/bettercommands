package com.ravistarr.bettercommands.attribute;

/**
 * A min/max range for one attribute, and the rules for turning a requested
 * range into a safe one. Pure logic, no Minecraft classes, so it is unit-testable.
 */
public record AttributeRange(double min, double max) {
    /** Bound applied to attributes this mod has no specific ceiling for (modded ones). */
    public static final double GENERIC_CEILING = 1.0E9;

    public double clamp(double value) {
        return Double.isNaN(value) ? min : Math.clamp(value, min, max);
    }

    /**
     * Builds the effective range from a requested one.
     *
     * <ul>
     *   <li>Non-finite requests fall back to the vanilla bound.</li>
     *   <li>Both ends are kept inside {@code ceiling}.</li>
     *   <li>The attribute's default value always stays inside the range, as vanilla requires.</li>
     * </ul>
     */
    public static AttributeRange resolve(AttributeRange vanilla, AttributeRange requested, AttributeRange ceiling, double defaultValue) {
        double min = Double.isFinite(requested.min) ? requested.min : vanilla.min;
        double max = Double.isFinite(requested.max) ? requested.max : vanilla.max;
        min = Math.clamp(min, ceiling.min, ceiling.max);
        max = Math.clamp(max, ceiling.min, ceiling.max);
        min = Math.min(min, defaultValue);
        max = Math.max(max, defaultValue);
        return new AttributeRange(min, max);
    }
}
