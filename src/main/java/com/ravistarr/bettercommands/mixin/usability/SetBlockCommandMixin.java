package com.ravistarr.bettercommands.mixin.usability;

import com.ravistarr.bettercommands.usability.UndoHistory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.commands.SetBlockCommand;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Saves the block for undo. */
@Mixin(SetBlockCommand.class)
abstract class SetBlockCommandMixin {
    @Inject(method = "setBlock", at = @At("HEAD"))
    private static void bettercommands$before(CommandSourceStack source, BlockPos pos,
                                              net.minecraft.commands.arguments.blocks.BlockInput block,
                                              @Coerce Object mode, java.util.function.Predicate<?> predicate,
                                              boolean strict, CallbackInfoReturnable<Integer> cir) {
        UndoHistory.before(source, List.of(new UndoHistory.Region(source.getLevel().dimension(), new BoundingBox(pos))));
    }

    @Inject(method = "setBlock", at = @At("RETURN"))
    private static void bettercommands$after(CommandSourceStack source, BlockPos pos,
                                             net.minecraft.commands.arguments.blocks.BlockInput block,
                                             @Coerce Object mode, java.util.function.Predicate<?> predicate,
                                             boolean strict, CallbackInfoReturnable<Integer> cir) {
        UndoHistory.after(source);
    }
}
