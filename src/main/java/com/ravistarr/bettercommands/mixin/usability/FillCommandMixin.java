package com.ravistarr.bettercommands.mixin.usability;

import com.ravistarr.bettercommands.usability.RiskyCommands;
import com.ravistarr.bettercommands.usability.UndoHistory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.FillCommand;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Confirmation for big fills, and saving the region for undo. */
@Mixin(FillCommand.class)
abstract class FillCommandMixin {
    @Inject(method = "fillBlocks", at = @At("HEAD"))
    private static void bettercommands$before(CommandSourceStack source, BoundingBox region,
                                              net.minecraft.commands.arguments.blocks.BlockInput target,
                                              @org.spongepowered.asm.mixin.injection.Coerce Object mode,
                                              java.util.function.Predicate<?> predicate, boolean strict,
                                              CallbackInfoReturnable<Integer> cir)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        RiskyCommands.checkFill(source, region);
        UndoHistory.before(source, List.of(new UndoHistory.Region(source.getLevel().dimension(), region)));
    }

    @Inject(method = "fillBlocks", at = @At("RETURN"))
    private static void bettercommands$after(CommandSourceStack source, BoundingBox region,
                                             net.minecraft.commands.arguments.blocks.BlockInput target,
                                             @org.spongepowered.asm.mixin.injection.Coerce Object mode,
                                             java.util.function.Predicate<?> predicate, boolean strict,
                                             CallbackInfoReturnable<Integer> cir) {
        UndoHistory.after(source);
    }
}
