package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.effect.RegenerationMobEffect")
public abstract class RegenerationMobEffectMixin {
    @Inject(method = "shouldApplyEffectTickThisTick", at = @At("HEAD"), cancellable = true)
    private void bettercommands$useSafeInterval(
        int tickCount,
        int amplifier,
        CallbackInfoReturnable<Boolean> callback
    ) {
        callback.setReturnValue(tickCount % EffectScaling.periodicInterval(50, amplifier) == 0);
    }
}
