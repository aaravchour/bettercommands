package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.effect.EffectBehavior;
import net.minecraft.world.effect.MobEffectUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectUtil.class)
public abstract class MobEffectUtilMixin {
    @Inject(method = "getDigSpeedAmplification", at = @At("RETURN"), cancellable = true)
    private static void bettereffectcommand$capDigSpeedAmplifier(CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(EffectBehavior.digSpeedAmplifier(callback.getReturnValue()));
    }
}
