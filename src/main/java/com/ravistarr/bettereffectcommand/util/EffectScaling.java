package com.ravistarr.bettereffectcommand.util;

public final class EffectScaling {
    public static final long MAX_LEVEL = (long) Integer.MAX_VALUE + 1L;
    private static final long VANILLA_OMEN_LEVEL_LIMIT = 5L;
    private static final int MAX_RAIDERS_PER_TYPE_PER_WAVE = 64;

    private EffectScaling() {
    }

    public static long levelFromAmplifier(int amplifier) {
        return (long) Math.max(amplifier, 0) + 1L;
    }

    public static int saturatingAddNonNegative(int left, int right) {
        long sum = (long) Math.max(left, 0) + Math.max(right, 0);
        return sum >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
    }

    public static int saturatingAddLevel(int currentLevel, int amplifier) {
        long sum = (long) Math.max(currentLevel, 0) + levelFromAmplifier(amplifier);
        return sum >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sum;
    }

    public static int saturatingMultiplyNonNegative(int left, int right) {
        long product = (long) Math.max(left, 0) * Math.max(right, 0);
        return product >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) product;
    }

    public static int durationForAmplifier(int ticksPerLevel, int amplifier) {
        long duration = (long) Math.max(ticksPerLevel, 0) * levelFromAmplifier(amplifier);
        return duration >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) duration;
    }

    public static int periodicInterval(int baseInterval, int amplifier) {
        if (baseInterval <= 1 || amplifier >= 30) {
            return 1;
        }
        return Math.max(1, baseInterval >> Math.max(amplifier, 0));
    }

    public static int naturalPercentage(int percentPerLevel, int amplifier) {
        long percent = (long) Math.max(percentPerLevel, 0) * levelFromAmplifier(amplifier);
        return (int) Math.min(percent, 100L);
    }

    public static int cappedAmplifier(int amplifier, int maximum) {
        return Math.min(Math.max(amplifier, 0), Math.max(maximum, 0));
    }

    public static int amplifierForLevelCap(int amplifier, long maximumLevel) {
        if (maximumLevel <= 0L) {
            return -1;
        }
        long maximumAmplifier = Math.min(maximumLevel - 1L, Integer.MAX_VALUE);
        return (int) Math.min(Math.max(amplifier, 0), maximumAmplifier);
    }

    public static int amplifierForLinearAmountCap(int amplifier, double amountPerLevel, double maximum) {
        if (!(amountPerLevel > 0.0) || !Double.isFinite(amountPerLevel)) {
            return Math.max(amplifier, 0);
        }
        double safeMaximum = Double.isFinite(maximum) ? Math.max(maximum, 0.0) : 0.0;
        long maximumLevel = (long) Math.floor(safeMaximum / amountPerLevel);
        return amplifierForLevelCap(amplifier, maximumLevel);
    }

    public static double linearAmount(double amountPerLevel, int amplifier) {
        long level = amplifier < 0 ? 0L : levelFromAmplifier(amplifier);
        double result = amountPerLevel * level;
        if (Double.isFinite(result)) {
            return result;
        }
        return Math.copySign(Double.MAX_VALUE, amountPerLevel);
    }

    public static double instantAmount(double baseAmount, int amplifier, double maximum) {
        double cap = finiteAtLeast(maximum, 1.0, 1.0);
        int exponent = Math.max(amplifier, 0);
        if (exponent > 1_023) {
            return cap;
        }
        double result = Math.scalb(Math.max(baseAmount, 0.0), exponent);
        return Double.isFinite(result) ? Math.min(result, cap) : cap;
    }

    public static int scaledInstantAmount(double baseAmount, int amplifier, double scale, double maximum) {
        double cap = Math.min(finiteAtLeast(maximum, 1.0, 1.0), Integer.MAX_VALUE);
        double safeScale = Double.isFinite(scale) ? Math.max(scale, 0.0) : 0.0;
        double scaled = instantAmount(baseAmount, amplifier, cap) * safeScale;
        return (int) Math.min(Math.floor(Math.min(scaled, cap) + 0.5), cap);
    }

    public static float hungerExhaustion(int amplifier) {
        double amount = 0.005 * levelFromAmplifier(amplifier);
        return (float) Math.min(amount, 40.0);
    }

    public static int saturationAmplifier(int amplifier) {
        return amplifierForLevelCap(amplifier, 20L);
    }

    public static float absorptionAmount(int amplifier, float maximum) {
        double cap = finiteAtLeast(maximum, 0.0, 0.0);
        double amount = 4.0 * levelFromAmplifier(amplifier);
        return (float) Math.min(amount, cap);
    }

    public static int challengeTierFromOmenLevel(long omenLevel) {
        long excess = omenLevel - VANILLA_OMEN_LEVEL_LIMIT;
        return excess <= 0L ? 0 : Long.SIZE - Long.numberOfLeadingZeros(excess);
    }

    public static int raidExtraWaves(long omenLevel, int maximumExtraWaves) {
        return Math.min(challengeTierFromOmenLevel(omenLevel), Math.max(maximumExtraWaves, 0));
    }

    public static int raidTotalWaves(int vanillaWaves, long omenLevel, int maximumExtraWaves) {
        int base = Math.max(vanillaWaves, 0);
        int vanillaBonus = omenLevel > 1L ? 1 : 0;
        return base + vanillaBonus + raidExtraWaves(omenLevel, maximumExtraWaves);
    }

    public static double boundedMultiplier(long omenLevel, double perTier, double maximum) {
        double cap = finiteAtLeast(maximum, 1.0, 1.0);
        double step = Double.isFinite(perTier) ? Math.max(perTier, 0.0) : 0.0;
        return Math.min(1.0 + challengeTierFromOmenLevel(omenLevel) * step, cap);
    }

    public static int scaledCount(int vanillaCount, double multiplier, int absoluteMaximum) {
        if (vanillaCount <= 0 || absoluteMaximum <= 0) {
            return 0;
        }
        double safeMultiplier = finiteAtLeast(multiplier, 1.0, 1.0);
        long scaled = (long) Math.ceil(vanillaCount * safeMultiplier);
        return (int) Math.min(Math.max(scaled, vanillaCount), absoluteMaximum);
    }

    public static double raidMobMultiplier(long omenLevel, double maximum) {
        return boundedMultiplier(omenLevel, 0.25, maximum);
    }

    public static double raidHealthMultiplier(long omenLevel, double maximum) {
        return boundedMultiplier(omenLevel, 0.375, maximum);
    }

    public static double raidDamageMultiplier(long omenLevel, double maximum) {
        return boundedMultiplier(omenLevel, 0.25, maximum);
    }

    public static int raidSpawnCount(int vanillaCount, long omenLevel, double maximumMultiplier) {
        return scaledCount(
            vanillaCount,
            raidMobMultiplier(omenLevel, maximumMultiplier),
            MAX_RAIDERS_PER_TYPE_PER_WAVE
        );
    }

    public static float raidEnchantOdds(long omenLevel) {
        if (omenLevel <= VANILLA_OMEN_LEVEL_LIMIT) {
            return switch ((int) omenLevel) {
                case 2 -> 0.1F;
                case 3 -> 0.25F;
                case 4 -> 0.5F;
                case 5 -> 0.75F;
                default -> 0.0F;
            };
        }
        return (float) Math.min(0.75 + challengeTierFromOmenLevel(omenLevel) * 0.05, 1.0);
    }

    public static int trialSimultaneousBonus(long omenLevel, int maximumBonus) {
        int proposed = (challengeTierFromOmenLevel(omenLevel) + 1) / 2;
        return Math.min(proposed, Math.max(maximumBonus, 0));
    }

    public static double trialMobMultiplier(long omenLevel, double maximum) {
        return boundedMultiplier(omenLevel, 0.25, maximum);
    }

    public static float scaledFiniteFloat(float vanillaValue, double multiplier) {
        double safeValue = Math.max(vanillaValue, 0.0F);
        double result = safeValue * finiteAtLeast(multiplier, 1.0, 1.0);
        return (float) Math.min(result, Float.MAX_VALUE);
    }

    public static float addToFiniteFloat(float vanillaValue, int addition) {
        double result = Math.max(vanillaValue, 0.0F) + Math.max(addition, 0);
        return (float) Math.min(result, Float.MAX_VALUE);
    }

    public static int trialSpawnInterval(int vanillaTicks, long omenLevel, int minimumTicks) {
        int floor = Math.max(minimumTicks, 1);
        if (vanillaTicks <= floor) {
            return floor;
        }
        double divisor = 1.0 + challengeTierFromOmenLevel(omenLevel) * 0.125;
        return Math.max(floor, (int) Math.floor(vanillaTicks / divisor));
    }

    public static int extraRewardRolls(long omenLevel, int maximumExtraRolls) {
        int proposed = challengeTierFromOmenLevel(omenLevel) / 3;
        return Math.min(proposed, Math.max(maximumExtraRolls, 0));
    }

    public static int rewardRollCount(long omenLevel, int maximumExtraRolls) {
        return 1 + extraRewardRolls(omenLevel, maximumExtraRolls);
    }

    public static int heroRewardAmplifier(int raidOmenLevel, int maximumRewardLevel) {
        int maximumAmplifier = Math.max(maximumRewardLevel, 1) - 1;
        return Math.min(Math.max(raidOmenLevel - 1, 0), maximumAmplifier);
    }

    private static double finiteAtLeast(double value, double minimum, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(value, minimum);
    }
}
