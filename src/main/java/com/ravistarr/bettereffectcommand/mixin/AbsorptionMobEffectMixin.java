package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.effect.AbsorptionMobEffect")
public abstract class AbsorptionMobEffectMixin {
    @Inject(method = "onEffectStarted", at = @At("RETURN"))
    private void bettereffectcommand$applyExactSafeAmount(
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
