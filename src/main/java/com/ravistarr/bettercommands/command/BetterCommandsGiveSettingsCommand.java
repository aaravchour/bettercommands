package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.GiveSettings;
import com.ravistarr.bettercommands.give.ItemCommandWriter;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /bettercommands give ...}: the /give settings, and {@code copy} for the held item. */
final class BetterCommandsGiveSettingsCommand {
    private static final SimpleCommandExceptionType EMPTY_HAND = new SimpleCommandExceptionType(
        Component.literal("Hold the item you want to copy in your main hand"));

    private BetterCommandsGiveSettingsCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return literal("give")
            .then(literal("copy").executes(ctx -> copy(ctx.getSource())))
            .then(toggle("enabled", s -> s.enabled, (s, v) -> s.enabled = v))
            .then(toggle("packIntoShulkerBoxes", s -> s.packIntoShulkerBoxes, (s, v) -> s.packIntoShulkerBoxes = v))
            .then(intSetting("maxTotalCount", 1, GiveSettings.MAX_TOTAL_CEILING, GiveSettings::totalLimit,
                (s, v) -> s.maxTotalCount = v))
            .then(intSetting("maxDropsPerPlayer", 1, GiveSettings.MAX_DROPS_CEILING, GiveSettings::dropLimit,
                (s, v) -> s.maxDropsPerPlayer = v));
    }

    private static int copy(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            throw EMPTY_HAND.create();
        }
        String command = "/" + ItemCommandWriter.giveCommand(held, source.getServer().registryAccess());
        Component button = Component.literal("[Copy /give command]").withStyle(style -> style
            .withColor(ChatFormatting.GREEN)
            .withClickEvent(new ClickEvent.CopyToClipboard(command))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
        source.sendSuccess(() -> Component.empty().append(button).append(" "
            + command.length() + " characters"), false);
        if (command.length() > ItemCommandWriter.CHAT_LIMIT) {
            source.sendSuccess(() -> Component.literal("That's longer than chat allows ("
                + ItemCommandWriter.CHAT_LIMIT + "). Paste it into a command block instead.")
                .withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> toggle(String name, Function<GiveSettings, Boolean> getter,
                                                                    BiConsumer<GiveSettings, Boolean> setter) {
        return literal(name)
            .executes(ctx -> set(ctx.getSource(), name, setter, !getter.apply(BetterCommandsConfig.give())))
            .then(argument("value", BooleanArgument.bool())
                .executes(ctx -> set(ctx.getSource(), name, setter, BooleanArgument.getBool(ctx, "value"))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> intSetting(String name, int min, int max,
                                                                        ToIntFunction<GiveSettings> getter,
                                                                        BiConsumer<GiveSettings, Integer> setter) {
        return literal(name)
            .executes(ctx -> {
                feedback(ctx.getSource(), name, getter.applyAsInt(BetterCommandsConfig.give()));
                return 1;
            })
            .then(argument("value", IntegerArgument.integer(min, max))
                .executes(ctx -> set(ctx.getSource(), name, setter, IntegerArgument.getInteger(ctx, "value"))));
    }

    private static <T> int set(CommandSourceStack source, String name, BiConsumer<GiveSettings, T> setter, T value) {
        setter.accept(BetterCommandsConfig.give(), value);
        BetterCommandsConfig.get().save();
        feedback(source, name, value);
        return 1;
    }

    private static void feedback(CommandSourceStack source, String name, Object value) {
        source.sendSuccess(() -> Component.literal("bettercommands give " + name + " = " + value), true);
    }
}
