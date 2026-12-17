package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectScaling;
import net.minecraft.world.effect.WitherMobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WitherMobEffect.class)
public abstract class WitherMobEffectMixin {
    @Inject(method = "shouldApplyEffectTickThisTick", at = @At("HEAD"), cancellable = true)
    private void bettercommands$useSafeInterval(
        int tickCount,
        int amplifier,
        CallbackInfoReturnable<Boolean> callback
    ) {
        callback.setReturnValue(tickCount % EffectScaling.periodicInterval(40, amplifier) == 0);
    }
}
