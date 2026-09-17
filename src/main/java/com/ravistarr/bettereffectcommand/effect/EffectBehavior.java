package com.ravistarr.bettereffectcommand.effect;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

public final class EffectBehavior {
    private EffectBehavior() {
    }

    public static int callbackAmplifier(MobEffect effect, int rawAmplifier) {
        int amplifier = Math.max(rawAmplifier, 0);
        if (same(effect, MobEffects.HUNGER)) {
            return EffectScaling.amplifierForLevelCap(amplifier, 8_000L);
        }
        if (same(effect, MobEffects.SATURATION)) {
            return EffectScaling.saturationAmplifier(amplifier);
        }
        if (same(effect, MobEffects.ABSORPTION)) {
            return absorptionAmplifier(amplifier);
        }

        return switch (EffectPolicies.forEffect(effect)) {
            case BINARY, TRIGGERED -> 0;
            case NUMERIC -> attributeAmplifier(effect, amplifier);
            case ENDPOINT, OMEN -> amplifier;
        };
    }

    public static int directAmplifier(MobEffect effect, int rawAmplifier) {
        int amplifier = Math.max(rawAmplifier, 0);
        if (same(effect, MobEffects.RESISTANCE)) {
            return Math.min(amplifier, 4);
        }
        if (same(effect, MobEffects.HERO_OF_THE_VILLAGE)) {
            return Math.min(amplifier, GameplayLimits.HERO_OF_THE_VILLAGE_LEVEL - 1);
        }
        if (isMovementMagnitude(effect)) {
            return Math.min(amplifier, GameplayLimits.MOVEMENT_AMPLIFIER);
        }
        return callbackAmplifier(effect, amplifier);
    }

    public static int attributeAmplifier(MobEffect effect, int rawAmplifier) {
        int amplifier = Math.max(rawAmplifier, 0);
        int movementLimit = GameplayLimits.MOVEMENT_AMPLIFIER;
        if (same(effect, MobEffects.SPEED)
            || same(effect, MobEffects.HASTE)
            || same(effect, MobEffects.MINING_FATIGUE)
            || same(effect, MobEffects.JUMP_BOOST)) {
            return Math.min(amplifier, movementLimit);
        }
        if (same(effect, MobEffects.SLOWNESS)) {
            return Math.min(amplifier, Math.min(movementLimit, 6));
        }
        if (same(effect, MobEffects.STRENGTH)) {
            return Math.min(amplifier, 682);
        }
        if (same(effect, MobEffects.WEAKNESS)) {
            return Math.min(amplifier, 511);
        }
        if (same(effect, MobEffects.HEALTH_BOOST)) {
            return Math.min(amplifier, 255);
        }
        if (same(effect, MobEffects.ABSORPTION)) {
            return absorptionAmplifier(amplifier);
        }
        if (same(effect, MobEffects.LUCK) || same(effect, MobEffects.UNLUCK)) {
            return Math.min(amplifier, 1_023);
        }
        if (same(effect, MobEffects.INVISIBILITY)) {
            return 0;
        }
        return amplifier;
    }

    public static int digSpeedAmplifier(int rawAmplifier) {
        return Math.min(Math.max(rawAmplifier, 0), GameplayLimits.MOVEMENT_AMPLIFIER);
    }

    private static int absorptionAmplifier(int amplifier) {
        return EffectScaling.amplifierForLinearAmountCap(
            amplifier,
            4.0,
            GameplayLimits.ABSORPTION_AMOUNT
        );
    }

    private static boolean isMovementMagnitude(MobEffect effect) {
        return same(effect, MobEffects.SPEED)
            || same(effect, MobEffects.SLOWNESS)
            || same(effect, MobEffects.HASTE)
            || same(effect, MobEffects.MINING_FATIGUE)
            || same(effect, MobEffects.JUMP_BOOST)
            || same(effect, MobEffects.LEVITATION)
            || same(effect, MobEffects.CONDUIT_POWER);
    }

    private static boolean same(MobEffect effect, net.minecraft.core.Holder<MobEffect> expected) {
        return effect == expected.value();
    }
}
