package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;

import static net.minecraft.commands.Commands.literal;

/** Registers the /bettercommands settings tree. */
public final class BetterCommandsCommand {
    private BetterCommandsCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = literal("bettercommands");
            BetterCommandsEnchantSettingsCommand.nodes().forEach(root::then);
            dispatcher.register(root);
        });
    }
}
