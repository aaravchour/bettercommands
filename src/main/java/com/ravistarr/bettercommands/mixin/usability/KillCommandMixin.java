package com.ravistarr.bettercommands.mixin.usability;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.usability.RiskyCommands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.KillCommand;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/** Asks before /kill hits other players or a lot of entities. */
@Mixin(KillCommand.class)
abstract class KillCommandMixin {
    @Inject(method = "kill", at = @At("HEAD"))
    private static void bettercommands$confirm(CommandSourceStack source, Collection<? extends Entity> targets,
                                               CallbackInfoReturnable<Integer> cir) throws CommandSyntaxException {
        RiskyCommands.checkKill(source, targets);
    }
}
