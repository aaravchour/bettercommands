package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import com.ravistarr.betterenchantcommand.util.ScalingMath;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantedCountIncreaseFunction.class)
public abstract class EnchantedCountIncreaseMixin {
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;grow(I)V"))
    private void betterenchantcommand$safeGrowth(ItemStack stack, int addition, Operation<Void> original) {
        stack.setCount(ScalingMath.boundedCount((long) stack.getCount() + addition, BetterEnchantCommandConfig.get().enchantedDropLimit()));
    }
}
