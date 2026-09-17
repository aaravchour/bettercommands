package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import net.minecraft.world.effect.PoisonMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PoisonMobEffect.class)
public abstract class PoisonMobEffectMixin {
    @Inject(method = "shouldApplyEffectTickThisTick", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$useSafeInterval(
        int tickCount,
        int amplifier,
        CallbackInfoReturnable<Boolean> callback
    ) {
        callback.setReturnValue(tickCount % EffectScaling.periodicInterval(25, amplifier) == 0);
    }
}
