package com.ravistarr.bettereffectcommand.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectScalingTest {
    @Test
    void convertsAmplifiersToLongLevelsWithoutWrapping() {
        assertEquals(1L, EffectScaling.levelFromAmplifier(0));
        assertEquals(2_147_483_648L, EffectScaling.levelFromAmplifier(Integer.MAX_VALUE));
    }

    @Test
    void saturatesIntegerArithmetic() {
        assertEquals(Integer.MAX_VALUE, EffectScaling.saturatingAddNonNegative(Integer.MAX_VALUE, 1));
        assertEquals(Integer.MAX_VALUE, EffectScaling.saturatingAddLevel(2, Integer.MAX_VALUE));
        assertEquals(6, EffectScaling.saturatingAddLevel(1, 4));
        assertEquals(Integer.MAX_VALUE, EffectScaling.saturatingMultiplyNonNegative(18_000, Integer.MAX_VALUE));
        assertEquals(Integer.MAX_VALUE, EffectScaling.durationForAmplifier(18_000, Integer.MAX_VALUE));
    }

    @Test
    void periodicIntervalsStopAtOneTick() {
        assertEquals(50, EffectScaling.periodicInterval(50, 0));
        assertEquals(25, EffectScaling.periodicInterval(50, 1));
        assertEquals(1, EffectScaling.periodicInterval(50, 30));
        assertEquals(1, EffectScaling.periodicInterval(50, Integer.MAX_VALUE));
    }

    @Test
    void naturalPercentagesStopAtOneHundred() {
        assertEquals(20, EffectScaling.naturalPercentage(5, 3));
        assertEquals(100, EffectScaling.naturalPercentage(5, Integer.MAX_VALUE));
    }

    @Test
    void magnitudesStayFiniteAndCapped() {
        assertEquals(48.0, EffectScaling.linearAmount(3.0, 15));
        assertEquals(
            GameplayLimits.INSTANT_EFFECT_AMOUNT,
            EffectScaling.instantAmount(6.0, Integer.MAX_VALUE, GameplayLimits.INSTANT_EFFECT_AMOUNT)
        );
        assertEquals(3, EffectScaling.scaledInstantAmount(6.0, 0, 0.5, GameplayLimits.INSTANT_EFFECT_AMOUNT));
        assertEquals(
            500_000,
            EffectScaling.scaledInstantAmount(6.0, Integer.MAX_VALUE, 0.5, GameplayLimits.INSTANT_EFFECT_AMOUNT)
        );
        assertEquals(
            GameplayLimits.ABSORPTION_AMOUNT,
            EffectScaling.absorptionAmount(Integer.MAX_VALUE, GameplayLimits.ABSORPTION_AMOUNT)
        );
        assertTrue(Double.isFinite(EffectScaling.linearAmount(Double.MAX_VALUE, Integer.MAX_VALUE)));
    }

    @Test
    void naturalMagnitudeCapsNeverOverflowAmplifierArithmetic() {
        assertEquals(19, EffectScaling.amplifierForLevelCap(Integer.MAX_VALUE, 20));
        assertEquals(-1, EffectScaling.amplifierForLevelCap(Integer.MAX_VALUE, 0));
        assertEquals(511, EffectScaling.amplifierForLinearAmountCap(Integer.MAX_VALUE, 4.0, 2_048.0));
        assertEquals(0.0, EffectScaling.linearAmount(4.0, -1));
        assertEquals(40.0F, EffectScaling.hungerExhaustion(Integer.MAX_VALUE));
        assertEquals(19, EffectScaling.saturationAmplifier(Integer.MAX_VALUE));
    }

    @Test
    void omenDifficultyIsVanillaThroughFiveThenLogarithmic() {
        assertEquals(0, EffectScaling.challengeTierFromOmenLevel(5));
        assertEquals(1, EffectScaling.challengeTierFromOmenLevel(6));
        assertEquals(2, EffectScaling.challengeTierFromOmenLevel(7));
        assertEquals(2, EffectScaling.challengeTierFromOmenLevel(8));
        assertEquals(3, EffectScaling.challengeTierFromOmenLevel(9));
        assertEquals(31, EffectScaling.challengeTierFromOmenLevel(2_147_483_648L));
    }

    @Test
    void workAndRewardScalingRespectIndependentCaps() {
        long maximumLevel = EffectScaling.MAX_LEVEL;
        assertEquals(GameplayLimits.RAID_EXTRA_WAVES, EffectScaling.raidExtraWaves(maximumLevel, GameplayLimits.RAID_EXTRA_WAVES));
        assertEquals(7, EffectScaling.raidTotalWaves(7, 1, GameplayLimits.RAID_EXTRA_WAVES));
        assertEquals(8, EffectScaling.raidTotalWaves(7, 5, GameplayLimits.RAID_EXTRA_WAVES));
        assertEquals(9, EffectScaling.raidTotalWaves(7, 6, GameplayLimits.RAID_EXTRA_WAVES));
        assertEquals(16, EffectScaling.raidTotalWaves(7, maximumLevel, GameplayLimits.RAID_EXTRA_WAVES));
        assertEquals(
            GameplayLimits.RAID_MOB_MULTIPLIER,
            EffectScaling.boundedMultiplier(maximumLevel, 0.25, GameplayLimits.RAID_MOB_MULTIPLIER)
        );
        assertEquals(1.25, EffectScaling.raidMobMultiplier(6, GameplayLimits.RAID_MOB_MULTIPLIER));
        assertEquals(1.375, EffectScaling.raidHealthMultiplier(6, GameplayLimits.RAID_HEALTH_MULTIPLIER));
        assertEquals(1.25, EffectScaling.raidDamageMultiplier(6, GameplayLimits.RAID_DAMAGE_MULTIPLIER));
        assertEquals(
            GameplayLimits.RAID_MOB_MULTIPLIER,
            EffectScaling.raidMobMultiplier(maximumLevel, GameplayLimits.RAID_MOB_MULTIPLIER)
        );
        assertEquals(
            GameplayLimits.RAID_HEALTH_MULTIPLIER,
            EffectScaling.raidHealthMultiplier(maximumLevel, GameplayLimits.RAID_HEALTH_MULTIPLIER)
        );
        assertEquals(
            GameplayLimits.RAID_DAMAGE_MULTIPLIER,
            EffectScaling.raidDamageMultiplier(maximumLevel, GameplayLimits.RAID_DAMAGE_MULTIPLIER)
        );
        assertEquals(0.75F, EffectScaling.raidEnchantOdds(5));
        assertEquals(0.8F, EffectScaling.raidEnchantOdds(6));
        assertEquals(1.0F, EffectScaling.raidEnchantOdds(maximumLevel));
        assertEquals(30, EffectScaling.scaledCount(10, 3.0, 64));
        assertEquals(21, EffectScaling.raidSpawnCount(7, maximumLevel, GameplayLimits.RAID_MOB_MULTIPLIER));
        assertEquals(1.25, EffectScaling.trialMobMultiplier(6, GameplayLimits.TRIAL_MOB_MULTIPLIER));
        assertEquals(
            GameplayLimits.TRIAL_MOB_MULTIPLIER,
            EffectScaling.trialMobMultiplier(maximumLevel, GameplayLimits.TRIAL_MOB_MULTIPLIER)
        );
        assertEquals(Float.MAX_VALUE, EffectScaling.scaledFiniteFloat(Float.MAX_VALUE, 3.0));
        assertEquals(Float.MAX_VALUE, EffectScaling.addToFiniteFloat(Float.MAX_VALUE, 6));
        assertEquals(
            GameplayLimits.TRIAL_SIMULTANEOUS_BONUS,
            EffectScaling.trialSimultaneousBonus(maximumLevel, GameplayLimits.TRIAL_SIMULTANEOUS_BONUS)
        );
        assertEquals(
            GameplayLimits.TRIAL_SPAWN_INTERVAL_TICKS,
            EffectScaling.trialSpawnInterval(40, maximumLevel, GameplayLimits.TRIAL_SPAWN_INTERVAL_TICKS)
        );
        assertEquals(
            GameplayLimits.EXTRA_REWARD_ROLLS,
            EffectScaling.extraRewardRolls(maximumLevel, GameplayLimits.EXTRA_REWARD_ROLLS)
        );
        assertEquals(1, EffectScaling.rewardRollCount(6, GameplayLimits.EXTRA_REWARD_ROLLS));
        assertEquals(4, EffectScaling.rewardRollCount(maximumLevel, GameplayLimits.EXTRA_REWARD_ROLLS));
        assertEquals(
            GameplayLimits.HERO_OF_THE_VILLAGE_LEVEL - 1,
            EffectScaling.heroRewardAmplifier(Integer.MAX_VALUE, GameplayLimits.HERO_OF_THE_VILLAGE_LEVEL)
        );
    }
}
