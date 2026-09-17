package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @ModifyReturnValue(method = "processProjectileCount", at = @At("RETURN"))
    private static int betterenchantcommand$boundedProjectileCount(int count) {
        return Math.min(count, BetterEnchantCommandConfig.get().projectileLimit());
    }
    @ModifyReturnValue(method = "processProjectileSpread", at = @At("RETURN"))
    private static float betterenchantcommand$boundedSpread(float angle) { return Math.min(angle, 180); }
    @ModifyReturnValue(method = {"modifyKnockback", "getTridentSpinAttackStrength"}, at = @At("RETURN"))
    private static float betterenchantcommand$boundedImpulse(float force) {
        return (float) Math.clamp(force, 0, BetterEnchantCommandConfig.get().impulseLimit());
    }
}

