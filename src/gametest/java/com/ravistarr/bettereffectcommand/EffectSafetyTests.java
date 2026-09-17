package com.ravistarr.bettereffectcommand;

import com.ravistarr.bettereffectcommand.effect.EffectBehavior;
import com.ravistarr.bettereffectcommand.effect.EffectPolicies;
import com.ravistarr.bettereffectcommand.effect.EffectPolicy;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.concurrent.atomic.AtomicInteger;

public final class EffectSafetyTests {
    @GameTest
    public void everyVanillaEffectHasAnExplicitPolicy(GameTestHelper helper) {
        var effects = helper.getLevel().registryAccess().lookupOrThrow(Registries.MOB_EFFECT);
        AtomicInteger vanillaCount = new AtomicInteger();
        effects.listElements().forEach(effect -> {
            if (effect.key().identifier().getNamespace().equals("minecraft")) {
                vanillaCount.incrementAndGet();
                check(
                    helper,
                    EffectPolicies.hasExplicitVanillaPolicy(effect.value()),
                    "Missing effect policy for " + effect.key().identifier()
                );
            }
        });

        check(
            helper,
            vanillaCount.get() == EffectPolicies.explicitVanillaPolicyCount(),
            "Policy table and vanilla registry have different sizes"
        );
        helper.succeed();
    }

    @GameTest
    public void maximumRawAmplifiersUseBoundedAttributeAndMotionValues(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, 2, 2, 2);
        cow.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, Integer.MAX_VALUE));
        cow.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, Integer.MAX_VALUE));
        cow.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 200, Integer.MAX_VALUE));

        check(helper, cow.getEffect(MobEffects.SPEED).getAmplifier() == Integer.MAX_VALUE, "Stored speed amplifier was changed");
        check(helper, Double.isFinite(cow.getAttributeValue(Attributes.MOVEMENT_SPEED)), "Movement speed became non-finite");
        check(helper, cow.getAttributeValue(Attributes.MOVEMENT_SPEED) < 100.0, "Movement speed exceeded the fixed work cap");
        check(
            helper,
            MobEffectUtil.getDigSpeedAmplification(cow) == GameplayLimits.MOVEMENT_AMPLIFIER,
            "Dig-speed amplifier did not use the shared cap"
        );
        check(helper, Float.isFinite(cow.getJumpBoostPower()), "Jump boost became non-finite");
        check(helper, cow.getJumpBoostPower() == 6.5F, "Jump boost did not use the default movement cap");
        helper.succeed();
    }

    @GameTest
    public void maximumAbsorptionUsesSharedAmountWithoutChangingLevel(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, 2, 2, 2);
        cow.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, Integer.MAX_VALUE));

        check(helper, cow.getEffect(MobEffects.ABSORPTION).getAmplifier() == Integer.MAX_VALUE, "Stored absorption amplifier was changed");
        check(
            helper,
            cow.getAbsorptionAmount() == GameplayLimits.ABSORPTION_AMOUNT,
            "Absorption did not stop at its shared amount cap"
        );
        check(helper, Float.isFinite(cow.getAbsorptionAmount()), "Absorption became non-finite");
        helper.succeed();
    }

    @GameTest
    public void periodicEffectsReachOneTickWithoutShiftWrap(GameTestHelper helper) {
        check(helper, MobEffects.REGENERATION.value().shouldApplyEffectTickThisTick(1, Integer.MAX_VALUE), "Regeneration max did not tick");
        check(helper, MobEffects.POISON.value().shouldApplyEffectTickThisTick(1, Integer.MAX_VALUE), "Poison max did not tick");
        check(helper, MobEffects.WITHER.value().shouldApplyEffectTickThisTick(1, Integer.MAX_VALUE), "Wither max did not tick");
        check(helper, !MobEffects.REGENERATION.value().shouldApplyEffectTickThisTick(49, 0), "Normal regeneration interval changed");
        check(helper, MobEffects.REGENERATION.value().shouldApplyEffectTickThisTick(50, 0), "Normal regeneration interval changed");
        helper.succeed();
    }

    @GameTest
    public void maximumInstantDamageAndResistanceReachNaturalEndpoints(GameTestHelper helper) {
        var victim = helper.spawn(EntityTypes.COW, 2, 2, 2);
        MobEffects.INSTANT_DAMAGE.value().applyInstantaneousEffect(
            helper.getLevel(),
            null,
            null,
            victim,
            Integer.MAX_VALUE,
            1.0
        );
        check(helper, victim.isDeadOrDying(), "Maximum instant damage wrapped to a harmless value");

        var protectedCow = helper.spawn(EntityTypes.COW, 4, 2, 2);
        protectedCow.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, Integer.MAX_VALUE));
        float health = protectedCow.getHealth();
        protectedCow.hurtServer(helper.getLevel(), protectedCow.damageSources().magic(), 10.0F);
        check(helper, protectedCow.getHealth() == health, "Maximum resistance wrapped below its natural endpoint");
        helper.succeed();
    }

    @GameTest
    public void binaryTriggeredAndOmenPoliciesDoNotMultiplyCallbackWork(GameTestHelper helper) {
        check(helper, EffectPolicies.forEffect(MobEffects.NIGHT_VISION.value()) == EffectPolicy.BINARY, "Night vision policy changed");
        check(helper, EffectBehavior.callbackAmplifier(MobEffects.NIGHT_VISION.value(), Integer.MAX_VALUE) == 0, "Binary effect scaled work");
        check(helper, EffectPolicies.forEffect(MobEffects.INFESTED.value()) == EffectPolicy.TRIGGERED, "Infested policy changed");
        check(helper, EffectBehavior.callbackAmplifier(MobEffects.INFESTED.value(), Integer.MAX_VALUE) == 0, "Triggered effect scaled work");
        check(helper, EffectPolicies.forEffect(MobEffects.BAD_OMEN.value()) == EffectPolicy.OMEN, "Bad Omen policy changed");
        check(
            helper,
            EffectBehavior.callbackAmplifier(MobEffects.BAD_OMEN.value(), Integer.MAX_VALUE) == Integer.MAX_VALUE,
            "Omen challenge level was truncated before encounter scaling"
        );
        helper.succeed();
    }

    @GameTest
    public void numericAndRewardPoliciesUseIndependentCaps(GameTestHelper helper) {
        check(
            helper,
            EffectBehavior.callbackAmplifier(MobEffects.HUNGER.value(), Integer.MAX_VALUE) == 7_999,
            "Hunger exceeded its natural exhaustion endpoint"
        );
        check(
            helper,
            EffectBehavior.callbackAmplifier(MobEffects.SATURATION.value(), Integer.MAX_VALUE) == 19,
            "Saturation exceeded the food endpoint"
        );
        check(
            helper,
            EffectBehavior.callbackAmplifier(MobEffects.ABSORPTION.value(), Integer.MAX_VALUE) == 511,
            "Absorption exceeded the fixed amount cap"
        );
        check(
            helper,
            EffectBehavior.directAmplifier(MobEffects.RESISTANCE.value(), Integer.MAX_VALUE) == 4,
            "Resistance exceeded its natural endpoint"
        );
        check(
            helper,
            EffectBehavior.directAmplifier(MobEffects.HERO_OF_THE_VILLAGE.value(), Integer.MAX_VALUE) == 9,
            "Hero reward behavior exceeded its independent cap"
        );
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
