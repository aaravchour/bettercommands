package com.ravistarr.bettercommands.mixin.enchant;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantCommand.class)
public abstract class EnchantCommandMixin {

    @WrapOperation(
        method = "enchant",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"
        )
    )
    private static int bettercommands$bypassMaxLevelCheck(Enchantment enchantment, Operation<Integer> original) {
        return Integer.MAX_VALUE;
    }

    @WrapOperation(
        method = "enchant",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;canEnchant(Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private static boolean bettercommands$bypassCompatibilityCheck(Enchantment enchantment, ItemStack stack, Operation<Boolean> original) {
        if (BetterCommandsConfig.enchantments().forceEnchantAnyItem) {
            return true;
        }

        return original.call(enchantment, stack);
    }
}
