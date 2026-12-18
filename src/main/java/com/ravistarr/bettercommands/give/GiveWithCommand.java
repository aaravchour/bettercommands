package com.ravistarr.bettercommands.give;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Adds {@code /give <targets> <item> [count] with <options>} next to vanilla's /give. Brigadier
 * merges it into the existing {@code give} node, so vanilla's forms keep working unchanged.
 */
public final class GiveWithCommand {
    private GiveWithCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("give")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .then(argument("targets", EntityArgument.players())
                .then(argument("item", ItemArgument.item())
                    .then(with(ctx -> 1))
                    .then(argument("count", IntegerArgument.integer(1))
                        .then(with(ctx -> IntegerArgument.getInteger(ctx, "count")))))));
    }

    private interface Count {
        int get(CommandContext<CommandSourceStack> context);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> with(Count count) {
        return literal("with").then(argument("options", StringArgument.greedyString())
            .suggests(SuggestionProviders.serverOnly((server, context, builder) -> GiveOptions.suggest(context, builder)))
            .executes(ctx -> {
                ItemStack stack = ItemArgument.getItem(ctx, "item").createItemStack(1);
                int optionsStart = ctx.getNodes().stream()
                    .filter(node -> node.getNode().getName().equals("options"))
                    .findFirst().orElseThrow().getRange().getStart();
                GiveOptions.apply(stack, ctx.getInput(), optionsStart, ctx.getSource().getServer().registryAccess());
                ItemStack checked = ItemStack.validateStrict(stack).getOrThrow(message ->
                    new CommandSyntaxException(null, Component.literal("Those options make an invalid item: " + message)));
                return GiveService.give(ctx.getSource(), checked,
                    EntityArgument.getPlayers(ctx, "targets"), count.get(ctx));
            }));
    }
}
