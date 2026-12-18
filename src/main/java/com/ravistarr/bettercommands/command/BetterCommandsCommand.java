package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.ravistarr.bettercommands.execute.ExecuteConditions;
import com.ravistarr.bettercommands.give.GiveWithCommand;
import com.ravistarr.bettercommands.locate.BetterLocateCommand;
import com.ravistarr.bettercommands.usability.EffectDurationCommand;
import com.ravistarr.bettercommands.usability.CopyLookedAt;
import com.ravistarr.bettercommands.usability.HelpExamples;
import com.ravistarr.bettercommands.usability.OldGameRuleCommand;
import com.ravistarr.bettercommands.usability.SummonWithCommand;
import com.ravistarr.bettercommands.usability.UndoHistory;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;

import static net.minecraft.commands.Commands.literal;

/** Registers the /bettercommands settings tree. */
public final class BetterCommandsCommand {
    private BetterCommandsCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // Same level as vanilla /attribute and /enchant: operators and command blocks only.
            LiteralArgumentBuilder<CommandSourceStack> root = literal("bettercommands")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
            BetterCommandsEnchantSettingsCommand.nodes().forEach(root::then);
            root.then(BetterCommandsAttributeSettingsCommand.node(registryAccess));
            root.then(BetterCommandsGiveSettingsCommand.node());
            root.then(BetterCommandsExecuteSettingsCommand.node());
            root.then(BetterCommandsLocateSettingsCommand.node());
            root.then(literal("copy").executes(ctx -> CopyLookedAt.copy(ctx.getSource())));
            root.then(literal("undo").executes(ctx -> UndoHistory.undo(ctx.getSource())));
            root.then(BetterCommandsUsabilitySettingsCommand.node());
            dispatcher.register(root);
            GiveWithCommand.register(dispatcher);
            ExecuteConditions.register(dispatcher, registryAccess);
            BetterLocateCommand.register(dispatcher);
            OldGameRuleCommand.register(dispatcher, registryAccess);
            EffectDurationCommand.register(dispatcher);
            SummonWithCommand.register(dispatcher);
            HelpExamples.register(dispatcher);
        });
    }
}
