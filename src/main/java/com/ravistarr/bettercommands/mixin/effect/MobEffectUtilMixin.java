package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectBehavior;
import net.minecraft.world.effect.MobEffectUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectUtil.class)
public abstract class MobEffectUtilMixin {
    @Inject(method = "getDigSpeedAmplification", at = @At("RETURN"), cancellable = true)
    private static void bettercommands$capDigSpeedAmplifier(CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(EffectBehavior.digSpeedAmplifier(callback.getReturnValue()));
    }
}
