package com.ravistarr.bettercommands.mixin.enchant;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.ReplaceDisk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ReplaceDisk.class)
public abstract class ReplaceDiskMixin {
    @WrapOperation(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/LevelBasedValue;calculate(I)F", ordinal = 0))
    private float bettercommands$boundedRadius(LevelBasedValue radius, int level, Operation<Float> original) {
        float result = radius instanceof LevelBasedValue.Clamped clamped
                ? Math.max(clamped.min(), clamped.value().calculate(level)) : original.call(radius, level);
        return Math.clamp(result, 0, BetterCommandsConfig.enchantments().effectRadiusLimit());
    }
}
