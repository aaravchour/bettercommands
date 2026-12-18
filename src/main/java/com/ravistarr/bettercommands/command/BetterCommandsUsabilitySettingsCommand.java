package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.UsabilitySettings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;
import java.util.function.Function;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /bettercommands usability ...}: the easier-commands settings. */
final class BetterCommandsUsabilitySettingsCommand {
    private BetterCommandsUsabilitySettingsCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return literal("usability")
            .then(toggle("didYouMean", s -> s.didYouMean, (s, v) -> s.didYouMean = v))
            .then(toggle("oldGameRuleNames", s -> s.oldGameRuleNames, (s, v) -> s.oldGameRuleNames = v))
            .then(toggle("timeUnits", s -> s.timeUnits, (s, v) -> s.timeUnits = v))
            .then(toggle("clickableResults", s -> s.clickableResults, (s, v) -> s.clickableResults = v))
            .then(toggle("helpExamples", s -> s.helpExamples, (s, v) -> s.helpExamples = v))
            .then(toggle("confirmRiskyCommands", s -> s.confirmRiskyCommands, (s, v) -> s.confirmRiskyCommands = v))
            .then(number("undoSteps", 0, UsabilitySettings.MAX_UNDO_STEPS_CEILING, s -> s.undoSteps,
                (s, v) -> s.undoSteps = v))
            .then(number("undoMaxBlocks", 1, UsabilitySettings.MAX_UNDO_BLOCKS_CEILING, s -> s.undoMaxBlocks,
                (s, v) -> s.undoMaxBlocks = v))
            .then(number("confirmKillAbove", 1, Integer.MAX_VALUE, s -> s.confirmKillAbove,
                (s, v) -> s.confirmKillAbove = v))
            .then(number("confirmFillAbove", 1, Integer.MAX_VALUE, s -> s.confirmFillAbove,
                (s, v) -> s.confirmFillAbove = v));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> toggle(String name,
                                                                    Function<UsabilitySettings, Boolean> getter,
                                                                    BiConsumer<UsabilitySettings, Boolean> setter) {
        return literal(name)
            .executes(ctx -> set(ctx.getSource(), name, setter, !getter.apply(BetterCommandsConfig.usability())))
            .then(argument("value", BooleanArgument.bool())
                .executes(ctx -> set(ctx.getSource(), name, setter, BooleanArgument.getBool(ctx, "value"))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> number(String name, int min, int max,
                                                                    Function<UsabilitySettings, Integer> getter,
                                                                    BiConsumer<UsabilitySettings, Integer> setter) {
        return literal(name)
            .executes(ctx -> {
                feedback(ctx.getSource(), name, getter.apply(BetterCommandsConfig.usability()));
                return 1;
            })
            .then(argument("value", IntegerArgument.integer(min, max))
                .executes(ctx -> set(ctx.getSource(), name, setter, IntegerArgument.getInteger(ctx, "value"))));
    }

    private static <T> int set(CommandSourceStack source, String name, BiConsumer<UsabilitySettings, T> setter, T value) {
        setter.accept(BetterCommandsConfig.usability(), value);
        BetterCommandsConfig.get().save();
        feedback(source, name, value);
        return 1;
    }

    private static void feedback(CommandSourceStack source, String name, Object value) {
        source.sendSuccess(() -> Component.literal("bettercommands usability " + name + " = " + value), true);
    }
}
