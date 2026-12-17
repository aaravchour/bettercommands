package com.ravistarr.bettercommands.mixin.enchant;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @ModifyReturnValue(method = "processProjectileCount", at = @At("RETURN"))
    private static int bettercommands$boundedProjectileCount(int count) {
        return Math.min(count, BetterCommandsConfig.enchantments().projectileLimit());
    }
    @ModifyReturnValue(method = "processProjectileSpread", at = @At("RETURN"))
    private static float bettercommands$boundedSpread(float angle) { return Math.min(angle, 180); }
    @ModifyReturnValue(method = {"modifyKnockback", "getTridentSpinAttackStrength"}, at = @At("RETURN"))
    private static float bettercommands$boundedImpulse(float force) {
        return (float) Math.clamp(force, 0, BetterCommandsConfig.enchantments().impulseLimit());
    }
}

