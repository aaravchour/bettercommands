package com.ravistarr.bettercommands.mixin.enchant;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.world.item.enchantment.effects.ApplyEntityImpulse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ApplyEntityImpulse.class)
public abstract class ApplyEntityImpulseMixin {
    @ModifyExpressionValue(method = "apply", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/LevelBasedValue;calculate(I)F"))
    private float bettercommands$boundedImpulse(float magnitude) {
        double limit = BetterCommandsConfig.enchantments().impulseLimit();
        return (float) Math.clamp(magnitude, -limit, limit);
    }
}
