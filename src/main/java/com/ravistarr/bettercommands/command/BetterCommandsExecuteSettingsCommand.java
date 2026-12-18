package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.ExecuteSettings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.gamerules.GameRules;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /bettercommands execute ...}: the /execute settings. */
final class BetterCommandsExecuteSettingsCommand {
    private BetterCommandsExecuteSettingsCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return literal("execute")
            .then(literal("enabled")
                .executes(ctx -> setEnabled(ctx.getSource(), !BetterCommandsConfig.execute().enabled))
                .then(argument("value", BooleanArgument.bool())
                    .executes(ctx -> setEnabled(ctx.getSource(), BooleanArgument.getBool(ctx, "value")))))
            .then(literal("maxBlocksCompared")
                .executes(ctx -> showLimit(ctx.getSource()))
                .then(argument("value", IntegerArgument.integer(0, ExecuteSettings.MAX_BLOCKS_CEILING))
                    .executes(ctx -> {
                        BetterCommandsConfig.execute().maxBlocksCompared = IntegerArgument.getInteger(ctx, "value");
                        BetterCommandsConfig.get().save();
                        return showLimit(ctx.getSource());
                    })));
    }

    private static int setEnabled(CommandSourceStack source, boolean value) {
        BetterCommandsConfig.execute().enabled = value;
        BetterCommandsConfig.get().save();
        source.sendSuccess(() -> Component.literal("bettercommands execute enabled = " + value), true);
        return 1;
    }

    private static int showLimit(CommandSourceStack source) {
        ExecuteSettings settings = BetterCommandsConfig.execute();
        int limit = settings.blocksLimit(source.getLevel().getGameRules().get(GameRules.MAX_BLOCK_MODIFICATIONS));
        String setting = settings.maxBlocksCompared == 0
            ? "0 (follows the max_block_modifications game rule)"
            : String.valueOf(settings.maxBlocksCompared);
        source.sendSuccess(() -> Component.literal("bettercommands execute maxBlocksCompared = " + setting
            + ". /execute if|unless blocks compares up to " + limit + " blocks here."), true);
        return limit;
    }
}
