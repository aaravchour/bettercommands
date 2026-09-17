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

@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$OreDrops")
public abstract class OreDropsMixin {
    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void betterenchantcommand$safeOre(RandomSource random, int count, int level, CallbackInfoReturnable<Integer> cir) {
        long multiplier = level > 0 ? Math.max(0, EnchantedLootMath.nextLong(random, (long) level + 2) - 1) + 1 : 1;
        cir.setReturnValue(ScalingMath.boundedCount(count * multiplier, BetterEnchantCommandConfig.get().enchantedDropLimit()));
    }
}
