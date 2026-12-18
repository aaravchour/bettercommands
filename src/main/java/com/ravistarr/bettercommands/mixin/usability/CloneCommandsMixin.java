package com.ravistarr.bettercommands.mixin.usability;

import com.llamalad7.mixinextras.sugar.Local;
import com.ravistarr.bettercommands.usability.UndoHistory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.CloneCommands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Saves both regions of a /clone for undo (a move empties the source). */
@Mixin(CloneCommands.class)
abstract class CloneCommandsMixin {
    @Inject(method = "clone", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;hasChunksAt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Z",
        ordinal = 0))
    private static void bettercommands$before(CallbackInfoReturnable<Integer> cir,
                                              @Local(argsOnly = true) CommandSourceStack source,
                                              @Local(ordinal = 0) BoundingBox from,
                                              @Local(ordinal = 1) BoundingBox destination,
                                              @Local(ordinal = 0) ServerLevel fromLevel,
                                              @Local(ordinal = 1) ServerLevel toLevel) {
        UndoHistory.before(source, List.of(
            new UndoHistory.Region(fromLevel.dimension(), from),
            new UndoHistory.Region(toLevel.dimension(), destination)));
    }

    @Inject(method = "clone", at = @At("RETURN"))
    private static void bettercommands$after(CallbackInfoReturnable<Integer> cir,
                                             @Local(argsOnly = true) CommandSourceStack source) {
        UndoHistory.after(source);
    }
}
