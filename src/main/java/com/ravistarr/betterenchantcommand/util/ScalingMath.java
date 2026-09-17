package com.ravistarr.betterenchantcommand.util;

/** Numeric boundaries shared by effect consumers. */
public final class ScalingMath {
    private ScalingMath() {}

    public static float finiteFloat(double value) {
        if (Double.isNaN(value)) return 0;
        return (float) Math.clamp(value, -Float.MAX_VALUE, Float.MAX_VALUE);
    }

    public static float protectionDamage(float damage, float protection) {
        // Preserve the vanilla curve through EPF 20, then keep reducing damage.
        return protection <= 20 ? damage * (1 - Math.max(0, protection) / 25)
                : (float) (damage * (4.0 / protection));
    }

    public static int boundedCount(long count, int limit) {
        return (int) Math.clamp(count, 0, limit);
    }
}
