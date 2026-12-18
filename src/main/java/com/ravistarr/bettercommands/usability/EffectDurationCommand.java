package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.mixin.usability.EffectCommandsInvoker;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.ResourceOrTagArgument;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.core.registries.Registries;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * {@code /effect give <targets> <effect> <duration>}: next to vanilla's whole-seconds argument, a
 * duration with units ({@code 90s}, {@code 5m}, {@code 1h30m}). Plain numbers still mean seconds,
 * because vanilla's argument is tried first.
 */
public final class EffectDurationCommand {
    private EffectDurationCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("effect")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .then(literal("give").then(argument("targets", EntityArgument.entities())
                .then(argument("effect", ResourceOrTagArgument.resourceOrTag(Registries.MOB_EFFECT))
                    .then(argument("duration", TimeArgument.time(20))
                        .executes(ctx -> give(ctx, 0, true))
                        .then(argument("amplifier", IntegerArgument.integer(0, Integer.MAX_VALUE))
                            .executes(ctx -> give(ctx, IntegerArgument.getInteger(ctx, "amplifier"), true))
                            .then(argument("hideParticles", BooleanArgument.bool())
                                .executes(ctx -> give(ctx, IntegerArgument.getInteger(ctx, "amplifier"),
                                    !BooleanArgument.getBool(ctx, "hideParticles"))))))))));
    }

    private static int give(CommandContext<CommandSourceStack> ctx, int amplifier, boolean particles)
        throws CommandSyntaxException {
        int ticks = IntegerArgument.getInteger(ctx, "duration");
        int seconds = Math.max(1, (ticks + 19) / 20);
        return EffectCommandsInvoker.bettercommands$giveEffect(ctx.getSource(), EntityArgument.getEntities(ctx, "targets"),
            EffectCommandsInvoker.bettercommands$getMobEffect(ctx, "effect"), seconds, amplifier, particles);
    }
}
