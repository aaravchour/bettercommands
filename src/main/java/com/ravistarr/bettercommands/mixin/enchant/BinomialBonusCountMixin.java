package com.ravistarr.bettercommands.mixin.enchant;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.enchant.EnchantedLootMath;
import com.ravistarr.bettercommands.enchant.ScalingMath;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$BinomialWithBonusCount")
public abstract class BinomialBonusCountMixin {
    @Shadow @Final private int extraRounds;
    @Shadow @Final private float probability;
    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void bettercommands$safeBinomial(RandomSource random, int count, int level, CallbackInfoReturnable<Integer> cir) {
        long trials = (long) level + extraRounds;
        if (trials > 4096) {
            cir.setReturnValue(EnchantedLootMath.binomial(random, count, trials, probability, BetterCommandsConfig.enchantments().enchantedDropLimit()));
        }
    }
    @com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "calculateNewCount", at = @At("RETURN"))
    private int bettercommands$limitDrops(int count) {
        return ScalingMath.boundedCount(count, BetterCommandsConfig.enchantments().enchantedDropLimit());
    }
}
