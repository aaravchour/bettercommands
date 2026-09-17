package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ravistarr.betterenchantcommand.util.ScalingMath;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({LevelBasedValue.Linear.class, LevelBasedValue.Exponent.class, LevelBasedValue.Fraction.class})
public abstract class FiniteLevelValueMixin {
    @ModifyReturnValue(method = "calculate", at = @At("RETURN"))
    private float betterenchantcommand$finiteResult(float result) {
        return ScalingMath.finiteFloat(result);
    }
}
