package com.ravistarr.betterenchantcommand.mixin;

import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import com.ravistarr.betterenchantcommand.util.EnchantedLootMath;
import com.ravistarr.betterenchantcommand.util.ScalingMath;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$UniformBonusCount")
public abstract class UniformBonusCountMixin {
    @Shadow @Final private int bonusMultiplier;
    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void betterenchantcommand$safeUniform(RandomSource random, int count, int level, CallbackInfoReturnable<Integer> cir) {
        long bound = Math.max(1, (long) bonusMultiplier * level + 1);
        cir.setReturnValue(ScalingMath.boundedCount(count + EnchantedLootMath.nextLong(random, bound), BetterEnchantCommandConfig.get().enchantedDropLimit()));
    }
}
