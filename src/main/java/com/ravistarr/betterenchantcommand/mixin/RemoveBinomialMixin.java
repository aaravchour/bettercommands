package com.ravistarr.betterenchantcommand.mixin;

import com.ravistarr.betterenchantcommand.util.EnchantedLootMath;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.effects.RemoveBinomial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RemoveBinomial.class)
public abstract class RemoveBinomialMixin {
    @Inject(method = "process", at = @At("HEAD"), cancellable = true)
    private void betterenchantcommand$boundedTailSampling(int level, RandomSource random, float n, CallbackInfoReturnable<Float> cir) {
        if (n <= 4096) return;
        double p = ((RemoveBinomial) (Object) this).chance().calculate(level);
        if (p <= 0) cir.setReturnValue(n);
        else if (p >= 1) cir.setReturnValue(0f);
        else if (n * p < 20) cir.setReturnValue(n - EnchantedLootMath.binomial(random, 0, (long) Math.ceil(n), p, Integer.MAX_VALUE));
        else if (n * (1 - p) < 20) cir.setReturnValue((float) EnchantedLootMath.binomial(random, 0, (long) Math.ceil(n), 1 - p, Integer.MAX_VALUE));
    }
}
