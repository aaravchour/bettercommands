package com.ravistarr.betterenchantcommand.mixin;

import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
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
    private int betterenchantcommand$removeAnvilCostLimit(int originalLimit) {
        if (BetterEnchantCommandConfig.get().removeAnvilCostLimit) {
            return Integer.MAX_VALUE;
        }
        return originalLimit;
    }
}
