package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectScaling;
import com.ravistarr.bettercommands.effect.GameplayLimits;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.effect.AbsorptionMobEffect")
public abstract class AbsorptionMobEffectMixin {
    @Inject(method = "onEffectStarted", at = @At("RETURN"))
    private void bettercommands$applyExactSafeAmount(
        LivingEntity mob,
        int amplifier,
        CallbackInfo callback
    ) {
        float desired = EffectScaling.absorptionAmount(
            amplifier,
            GameplayLimits.ABSORPTION_AMOUNT
        );
        mob.setAbsorptionAmount(Math.max(mob.getAbsorptionAmount(), desired));
    }
}
