package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import net.minecraft.world.item.enchantment.effects.ExplodeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExplodeEffect.class)
public abstract class ExplodeEffectMixin {
    @ModifyExpressionValue(method = "lambda$apply$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/LevelBasedValue;calculate(I)F"))
    private static float betterenchantcommand$boundedKnockback(float magnitude) {
        return (float) Math.clamp(magnitude, 0, BetterEnchantCommandConfig.get().impulseLimit());
    }
}
