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

@Mixin(targets = "net.minecraft.world.level.storage.loot.functions.ApplyBonusCount$UniformBonusCount")
public abstract class UniformBonusCountMixin {
    @Shadow @Final private int bonusMultiplier;
    @Inject(method = "calculateNewCount", at = @At("HEAD"), cancellable = true)
    private void bettercommands$safeUniform(RandomSource random, int count, int level, CallbackInfoReturnable<Integer> cir) {
        long bound = Math.max(1, (long) bonusMultiplier * level + 1);
        cir.setReturnValue(ScalingMath.boundedCount(count + EnchantedLootMath.nextLong(random, bound), BetterCommandsConfig.enchantments().enchantedDropLimit()));
    }
}
