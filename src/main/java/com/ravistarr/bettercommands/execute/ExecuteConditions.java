package com.ravistarr.bettercommands.execute;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.RangeArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Collections;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Extra {@code /execute if|unless} conditions, merged into vanilla's /execute tree:
 * <ul>
 *   <li>{@code entities <targets> <range>}: how many entities match, e.g. {@code 5..}</li>
 *   <li>{@code chance <0-1>}: passes at random with that probability</li>
 *   <li>{@code gamerule <rule> <value>}: a game rule's value; integer rules take a range, e.g. {@code 3..}</li>
 * </ul>
 * Like vanilla conditions they continue the chain, or report pass/fail when they end the command.
 */
public final class ExecuteConditions {
    private static final SimpleCommandExceptionType FAILED = new SimpleCommandExceptionType(
        Component.translatable("commands.execute.conditional.fail"));
    private static final DynamicCommandExceptionType FAILED_COUNT = new DynamicCommandExceptionType(
        count -> Component.translatable("commands.execute.conditional.fail_count", count));
    private static final SimpleCommandExceptionType DISABLED = new SimpleCommandExceptionType(
        Component.literal("This /execute condition is turned off (/bettercommands execute enabled)"));

    private ExecuteConditions() {
    }

    /** A condition's result: whether it holds, and, for counting conditions, the count to report. */
    private record Result(boolean holds, int count, boolean counted) {
        static Result of(boolean holds) {
            return new Result(holds, holds ? 1 : 0, false);
        }

        static Result counted(boolean holds, int count) {
            return new Result(holds, count, true);
        }
    }

    private interface Check {
        Result test(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext buildContext) {
        CommandNode<CommandSourceStack> execute = dispatcher.getRoot().getChild("execute");
        if (execute == null) {
            return;
        }
        dispatcher.register(literal("execute")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .then(conditions(execute, literal("if"), true, buildContext))
            .then(conditions(execute, literal("unless"), false, buildContext)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> conditions(CommandNode<CommandSourceStack> execute,
                                                                        LiteralArgumentBuilder<CommandSourceStack> node,
                                                                        boolean expected,
                                                                        CommandBuildContext buildContext) {
        node.then(literal("entities").then(argument("targets", EntityArgument.entities())
            .then(condition(execute, argument("count", RangeArgument.intRange()), expected, ctx -> {
                int count = EntityArgument.getOptionalEntities(ctx, "targets").size();
                return Result.counted(RangeArgument.Ints.getRange(ctx, "count").matches(count), count);
            }))));
        node.then(literal("chance").then(condition(execute, argument("probability", DoubleArgument.doubleArg(0, 1)),
            expected, ctx -> {
                double probability = DoubleArgument.getDouble(ctx, "probability");
                return Result.of(ctx.getSource().getLevel().getRandom().nextDouble() < probability);
            })));
        LiteralArgumentBuilder<CommandSourceStack> gamerule = literal("gamerule");
        new GameRules(buildContext.enabledFeatures()).availableRules().forEach(rule -> {
            gamerule.then(gameRule(execute, literal(rule.id()), rule, expected));
            gamerule.then(gameRule(execute, literal(rule.getIdentifier().toString()), rule, expected));
        });
        node.then(gamerule);
        return node;
    }

    private static <T> LiteralArgumentBuilder<CommandSourceStack> gameRule(CommandNode<CommandSourceStack> execute,
                                                                           LiteralArgumentBuilder<CommandSourceStack> name,
                                                                           GameRule<T> rule, boolean expected) {
        if (rule.valueClass() == Integer.class) {
            return name.then(condition(execute, argument("value", RangeArgument.intRange()), expected, ctx -> {
                int value = (Integer) current(ctx, rule);
                return Result.counted(RangeArgument.Ints.getRange(ctx, "value").matches(value), value);
            }));
        }
        return name.then(condition(execute, argument("value", rule.argument()), expected,
            ctx -> Result.of(current(ctx, rule).equals(ctx.getArgument("value", rule.valueClass())))));
    }

    private static <T> T current(CommandContext<CommandSourceStack> context, GameRule<T> rule) {
        return context.getSource().getLevel().getGameRules().get(rule);
    }

    /** Same shape as vanilla's conditionals: fork into the rest of the chain, or report when last. */
    private static <B extends ArgumentBuilder<CommandSourceStack, B>> B condition(
        CommandNode<CommandSourceStack> execute, B builder, boolean expected, Check check) {
        builder.fork(execute, ctx -> {
            Result result = checked(ctx, check);
            return result.holds() == expected
                ? Collections.singleton(ctx.getSource())
                : Collections.<CommandSourceStack>emptyList();
        });
        builder.executes(ctx -> {
            Result result = checked(ctx, check);
            if (result.holds() != expected) {
                throw result.counted() ? FAILED_COUNT.create(result.count()) : FAILED.create();
            }
            if (expected && result.counted()) {
                // Like vanilla's "if entity": returning the count lets "execute store result" save it.
                ctx.getSource().sendSuccess(() ->
                    Component.translatable("commands.execute.conditional.pass_count", result.count()), false);
                return result.count();
            }
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.execute.conditional.pass"), false);
            return 1;
        });
        return builder;
    }

    private static Result checked(CommandContext<CommandSourceStack> context, Check check) throws CommandSyntaxException {
        if (!BetterCommandsConfig.execute().enabled) {
            throw DISABLED.create();
        }
        return check.test(context);
    }
}
