package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.effect.HealOrHarmMobEffect")
public abstract class HealOrHarmMobEffectMixin {
    @Shadow @Final private boolean isHarm;

    @Inject(method = "applyEffectTick", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$applyCappedTickAmount(
        ServerLevel level,
        LivingEntity mob,
        int amplifier,
        CallbackInfoReturnable<Boolean> callback
    ) {
        float amount = (float) EffectScaling.instantAmount(
            this.isHarm == mob.isInvertedHealAndHarm() ? 4.0 : 6.0,
            amplifier,
            GameplayLimits.INSTANT_EFFECT_AMOUNT
        );
        if (this.isHarm == mob.isInvertedHealAndHarm()) {
            mob.heal(amount);
        } else {
            mob.hurtServer(level, mob.damageSources().magic(), amount);
        }
        callback.setReturnValue(true);
    }

    @Inject(method = "applyInstantaneousEffect", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$applyCappedInstantAmount(
        ServerLevel level,
        @Nullable Entity source,
        @Nullable Entity owner,
        LivingEntity mob,
        int amplifier,
        double scale,
        CallbackInfo callback
    ) {
        int amount = EffectScaling.scaledInstantAmount(
            this.isHarm == mob.isInvertedHealAndHarm() ? 4.0 : 6.0,
            amplifier,
            scale,
            GameplayLimits.INSTANT_EFFECT_AMOUNT
        );
        if (this.isHarm == mob.isInvertedHealAndHarm()) {
            mob.heal(amount);
        } else if (source == null) {
            mob.hurtServer(level, mob.damageSources().magic(), amount);
        } else {
            mob.hurtServer(level, mob.damageSources().indirectMagic(source, owner), amount);
        }
        callback.cancel();
    }
}
