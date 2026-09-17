package com.ravistarr.bettereffectcommand.mixin;

import net.minecraft.server.commands.EffectCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(EffectCommands.class)
public abstract class EffectCommandsMixin {
    @ModifyConstant(method = "register", constant = @Constant(intValue = 255))
    private static int bettereffectcommand$removeAmplifierArgumentLimit(int originalMaximum) {
        return Integer.MAX_VALUE;
    }
}
