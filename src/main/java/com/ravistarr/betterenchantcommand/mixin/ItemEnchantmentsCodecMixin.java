package com.ravistarr.betterenchantcommand.mixin;

import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemEnchantments.class)
public abstract class ItemEnchantmentsCodecMixin {

    @ModifyArg(
        method = "<clinit>",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/serialization/Codec;intRange(II)Lcom/mojang/serialization/Codec;"
        ),
        index = 1
    )
    private static int betterenchantcommand$removeCodecLevelCap(int max) {
        return Integer.MAX_VALUE;
    }
}
