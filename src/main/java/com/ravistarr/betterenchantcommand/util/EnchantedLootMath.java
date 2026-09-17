package com.ravistarr.betterenchantcommand.util;

import net.minecraft.util.RandomSource;

public final class EnchantedLootMath {
    private EnchantedLootMath() {}

    public static long nextLong(RandomSource random, long bound) {
        if (bound <= Integer.MAX_VALUE) return random.nextInt((int) Math.max(1, bound));
        long bits, result;
        do {
            bits = random.nextLong() >>> 1;
            result = bits % bound;
        } while (bits - result + (bound - 1) < 0);
        return result;
    }

    /** Geometric waiting times sample a binomial without iterating once per level. */
    public static int binomial(RandomSource random, int count, long trials, double chance, int limit) {
        if (chance <= 0 || trials <= 0) return ScalingMath.boundedCount(count, limit);
        if (chance >= 1) return ScalingMath.boundedCount(count + trials, limit);
        double logFailure = Math.log1p(-chance);
        while (trials > 0 && count < limit) {
            double failures = Math.floor(Math.log1p(-random.nextDouble()) / logFailure);
            if (failures >= trials) break;
            trials -= (long) failures + 1;
            count++;
        }
        return ScalingMath.boundedCount(count, limit);
    }
}
