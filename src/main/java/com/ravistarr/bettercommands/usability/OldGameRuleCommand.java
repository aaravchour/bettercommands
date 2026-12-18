package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Map;
import java.util.stream.Collectors;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Accepts pre-26.4 game rule names in {@code /gamerule}, such as {@code keepInventory} or
 * {@code doDaylightCycle}, and says what the rule is called now. Rules whose meaning flipped
 * ({@code disableRaids} became {@code raids}) take and show values in the old sense.
 */
public final class OldGameRuleCommand {
    private static final SimpleCommandExceptionType OFF = new SimpleCommandExceptionType(Component.literal(
        "Old game rule names are turned off (/bettercommands usability oldGameRuleNames)"));

    private OldGameRuleCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        Map<String, GameRule<?>> rules = new GameRules(context.enabledFeatures()).availableRules()
            .collect(Collectors.toMap(GameRule::id, rule -> rule));
        LiteralArgumentBuilder<CommandSourceStack> gamerule = literal("gamerule")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
        OldGameRuleNames.RENAMES.forEach((oldName, rename) -> {
            GameRule<?> rule = rules.get(rename.newName());
            if (rule != null && !rules.containsKey(oldName)) {
                gamerule.then(oldRule(oldName, rule, rename.inverted()));
            }
        });
        dispatcher.register(gamerule);
    }

    private static <T> LiteralArgumentBuilder<CommandSourceStack> oldRule(String oldName, GameRule<T> rule,
                                                                         boolean inverted) {
        return literal(oldName)
            .executes(ctx -> query(ctx.getSource(), oldName, rule, inverted))
            .then(argument("value", rule.argument()).executes(ctx -> set(ctx, oldName, rule, inverted)));
    }

    @SuppressWarnings("unchecked")
    private static <T> T flip(T value, boolean inverted) {
        return inverted && value instanceof Boolean b ? (T) Boolean.valueOf(!b) : value;
    }

    private static <T> int query(CommandSourceStack source, String oldName, GameRule<T> rule, boolean inverted)
        throws CommandSyntaxException {
        checkOn();
        T value = flip(source.getLevel().getGameRules().get(rule), inverted);
        source.sendSuccess(() -> Component.translatable("commands.gamerule.query", oldName, rule.serialize(value)),
            false);
        renamed(source, oldName, rule, inverted);
        return rule.getCommandResult(value);
    }

    private static <T> int set(CommandContext<CommandSourceStack> ctx, String oldName, GameRule<T> rule,
                               boolean inverted) throws CommandSyntaxException {
        checkOn();
        CommandSourceStack source = ctx.getSource();
        T typed = ctx.getArgument("value", rule.valueClass());
        T value = flip(typed, inverted);
        source.getLevel().getGameRules().set(rule, value, source.getServer());
        source.sendSuccess(() -> Component.translatable("commands.gamerule.set", oldName, rule.serialize(typed)), true);
        renamed(source, oldName, rule, inverted);
        return rule.getCommandResult(value);
    }

    private static <T> void renamed(CommandSourceStack source, String oldName, GameRule<T> rule, boolean inverted) {
        String now = inverted
            ? oldName + " is now " + rule.id() + ", with the opposite meaning."
            : oldName + " is now called " + rule.id() + ".";
        source.sendSuccess(() -> Component.literal(now).withStyle(ChatFormatting.GRAY), false);
    }

    private static void checkOn() throws CommandSyntaxException {
        if (!BetterCommandsConfig.usability().oldGameRuleNames) {
            throw OFF.create();
        }
    }
}
