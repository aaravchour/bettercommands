package com.ravistarr.bettercommands.mixin.attribute;

import com.ravistarr.bettercommands.attribute.AttributeLimits;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps vanilla's fixed attribute cap for the configured /attribute limits. */
@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin {
    @Inject(method = "sanitizeValue", at = @At("RETURN"), cancellable = true)
    private void bettercommands$applyConfiguredRange(double value, CallbackInfoReturnable<Double> callback) {
        RangedAttribute self = (RangedAttribute) (Object) this;
        double result = AttributeLimits.sanitize(self, value, callback.getReturnValueD());
        if (result != callback.getReturnValueD()) {
            callback.setReturnValue(result);
        }
    }
}
