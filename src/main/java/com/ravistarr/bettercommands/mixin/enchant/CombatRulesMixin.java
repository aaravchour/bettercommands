package com.ravistarr.bettercommands.mixin.enchant;

import com.ravistarr.bettercommands.enchant.ScalingMath;
import net.minecraft.world.damagesource.CombatRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CombatRules.class)
public abstract class CombatRulesMixin {
    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("HEAD"), cancellable = true)
    private static void bettercommands$scaleProtection(float damage, float protection, CallbackInfoReturnable<Float> cir) {
        if (protection > 20) cir.setReturnValue(ScalingMath.protectionDamage(damage, protection));
    }
}
