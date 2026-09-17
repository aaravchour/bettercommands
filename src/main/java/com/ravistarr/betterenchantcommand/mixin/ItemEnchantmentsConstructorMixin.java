package com.ravistarr.betterenchantcommand.mixin;

import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ItemEnchantments.class)
public class ItemEnchantmentsConstructorMixin {

    @ModifyConstant(
        method = "<init>",
        constant = @Constant(intValue = 255)
    )
    private static int betterenchantcommand$removeConstructorLevelCap(int threshold) {
        return Integer.MAX_VALUE;
    }
}
