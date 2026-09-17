package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import net.minecraft.world.item.enchantment.effects.ApplyEntityImpulse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ApplyEntityImpulse.class)
public abstract class ApplyEntityImpulseMixin {
    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/LevelBasedValue;calculate(I)F"))
    private float betterenchantcommand$boundedImpulse(float magnitude) {
        double limit = BetterEnchantCommandConfig.get().impulseLimit();
        return (float) Math.clamp(magnitude, -limit, limit);
    }
}
