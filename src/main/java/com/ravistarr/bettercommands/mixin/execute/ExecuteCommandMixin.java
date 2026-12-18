package com.ravistarr.bettercommands.mixin.execute;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.server.commands.ExecuteCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Replaces the hardcoded 32768-block limit of {@code /execute if|unless blocks}, in both the check
 * and the error message, with the configured limit (by default the max_block_modifications rule).
 */
@Mixin(ExecuteCommand.class)
abstract class ExecuteCommandMixin {
    private static final String CHECK_REGIONS =
        "checkRegions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Z)Ljava/util/OptionalInt;";

    @ModifyExpressionValue(method = CHECK_REGIONS, at = @At(value = "CONSTANT", args = "longValue=32768"))
    private static long bettercommands$areaLimit(long original, @Local(argsOnly = true) ServerLevel level) {
        return limit(level);
    }

    @ModifyExpressionValue(method = CHECK_REGIONS, at = @At(value = "CONSTANT", args = "intValue=32768"))
    private static int bettercommands$areaLimitMessage(int original, @Local(argsOnly = true) ServerLevel level) {
        return limit(level);
    }

    private static int limit(ServerLevel level) {
        return BetterCommandsConfig.execute().blocksLimit(level.getGameRules().get(GameRules.MAX_BLOCK_MODIFICATIONS));
    }
}
