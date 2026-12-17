package com.ravistarr.bettercommands.mixin.enchant;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AnvilMenu.class)
public abstract class AnvilScreenHandlerMixin {

    @ModifyConstant(
        method = "createResult",
        constant = @Constant(intValue = 40)
    )
    private int bettercommands$removeAnvilCostLimit(int originalLimit) {
        if (BetterCommandsConfig.enchantments().removeAnvilCostLimit) {
            return Integer.MAX_VALUE;
        }
        return originalLimit;
    }
}
