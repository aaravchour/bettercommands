package com.ravistarr.bettercommands.mixin.enchant;

import com.ravistarr.bettercommands.enchant.ScalingMath;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Square in double precision before narrowing; int multiplication wraps at level 46341. */
@Mixin(LevelBasedValue.LevelsSquared.class)
public abstract class LevelBasedValueMixin {
    @Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
    private void bettercommands$safeSquare(int level, CallbackInfoReturnable<Float> cir) {
        var value = (LevelBasedValue.LevelsSquared) (Object) this;
        cir.setReturnValue(ScalingMath.finiteFloat((double) level * level + value.added()));
    }
}
