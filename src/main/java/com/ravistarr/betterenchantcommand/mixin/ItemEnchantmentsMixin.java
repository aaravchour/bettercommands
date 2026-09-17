package com.ravistarr.betterenchantcommand.mixin;

import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemEnchantments.Mutable.class)
public abstract class ItemEnchantmentsMixin {

    @ModifyArg(
        method = "set",
        at = @At(
            value = "INVOKE",
            target = "Ljava/lang/Math;min(II)I"
        ),
        index = 1
    )
    private int betterenchantcommand$removeLevelCapSet(int cap) {
        return Integer.MAX_VALUE;
    }

    @ModifyArg(
        method = "upgrade",
        at = @At(
            value = "INVOKE",
            target = "Ljava/lang/Math;min(II)I"
        ),
        index = 1
    )
    private int betterenchantcommand$removeLevelCapUpgrade(int cap) {
        return Integer.MAX_VALUE;
    }
}
