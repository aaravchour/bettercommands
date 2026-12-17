package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.ravistarr.bettercommands.attribute.AttributeLimits;
import com.ravistarr.bettercommands.attribute.AttributeRange;
import com.ravistarr.bettercommands.attribute.AttributeSync;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

import java.util.Map;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * {@code /bettercommands attribute ...}: view and change the /attribute limits.
 *
 * <pre>
 * /bettercommands attribute                         list the limits in force
 * /bettercommands attribute enabled [true|false]    turn the whole module on or off
 * /bettercommands attribute &lt;attribute&gt;             show one attribute's range
 * /bettercommands attribute &lt;attribute&gt; min|max &lt;value&gt;
 * /bettercommands attribute &lt;attribute&gt; reset       back to vanilla's range
 * /bettercommands attribute &lt;attribute&gt; default     back to this mod's default
 * </pre>
 */
final class BetterCommandsAttributeSettingsCommand {
    private static final DynamicCommandExceptionType ERROR_LOCKED = new DynamicCommandExceptionType(
        id -> Component.literal(id + " can't be changed: values outside its vanilla range break game logic"));

    private BetterCommandsAttributeSettingsCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node(CommandBuildContext context) {
        return literal("attribute")
            .executes(BetterCommandsAttributeSettingsCommand::list)
            .then(literal("enabled")
                .executes(ctx -> setEnabled(ctx, !BetterCommandsConfig.attributes().enabled))
                .then(argument("value", BoolArgumentType.bool())
                    .executes(ctx -> setEnabled(ctx, BoolArgumentType.getBool(ctx, "value")))))
            .then(argument("attribute", ResourceArgument.resource(context, Registries.ATTRIBUTE))
                .executes(BetterCommandsAttributeSettingsCommand::show)
                .then(literal("min").then(argument("value", DoubleArgumentType.doubleArg())
                    .executes(ctx -> setBound(ctx, true, DoubleArgumentType.getDouble(ctx, "value")))))
                .then(literal("max").then(argument("value", DoubleArgumentType.doubleArg())
                    .executes(ctx -> setBound(ctx, false, DoubleArgumentType.getDouble(ctx, "value")))))
                .then(literal("reset").executes(ctx -> reset(ctx, false)))
                .then(literal("default").executes(ctx -> reset(ctx, true))));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        Map<Identifier, AttributeRange> limits = AttributeLimits.serverLimitsById();
        boolean enabled = BetterCommandsConfig.attributes().enabled;
        ctx.getSource().sendSuccess(() -> Component.literal("Attribute limits " + (enabled ? "on" : "off")
            + ", " + limits.size() + " overridden"), false);
        limits.forEach((id, range) -> ctx.getSource().sendSuccess(
            () -> Component.literal("  " + id + ": " + format(range)), false));
        return limits.size();
    }

    private static int setEnabled(CommandContext<CommandSourceStack> ctx, boolean enabled) {
        BetterCommandsConfig.attributes().enabled = enabled;
        save(ctx);
        ctx.getSource().sendSuccess(() -> Component.literal("bettercommands attribute enabled = " + enabled), true);
        return 1;
    }

    private static int show(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Holder<Attribute> holder = ResourceArgument.getAttribute(ctx, "attribute");
        Identifier id = AttributeLimits.id(holder);
        AttributeRange active = AttributeLimits.serverLimitsById().get(id);
        String vanilla = holder.value() instanceof RangedAttribute ranged ? format(AttributeLimits.vanilla(ranged)) : "unbounded";
        String message = id + ": " + (active == null ? "vanilla " + vanilla : format(active) + " (vanilla " + vanilla + ")")
            + (AttributeLimits.LOCKED.contains(id) ? ", locked" : ", ceiling " + format(AttributeLimits.ceiling(id)));
        ctx.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int setBound(CommandContext<CommandSourceStack> ctx, boolean min, double value) throws CommandSyntaxException {
        Identifier id = overridable(ctx);
        BetterCommandsConfig.Limit limit = BetterCommandsConfig.attributes().limits
            .computeIfAbsent(id.toString(), key -> new BetterCommandsConfig.Limit());
        if (min) {
            limit.min = value;
        } else {
            limit.max = value;
        }
        save(ctx);
        return feedback(ctx, id);
    }

    private static int reset(CommandContext<CommandSourceStack> ctx, boolean toModDefault) throws CommandSyntaxException {
        Identifier id = overridable(ctx);
        Map<String, BetterCommandsConfig.Limit> limits = BetterCommandsConfig.attributes().limits;
        BetterCommandsConfig.Limit preset = BetterCommandsConfig.AttributeSettings.defaultLimits().get(id.toString());
        if (toModDefault && preset != null) {
            limits.put(id.toString(), preset);
        } else {
            limits.remove(id.toString());
        }
        save(ctx);
        return feedback(ctx, id);
    }

    private static Identifier overridable(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Identifier id = AttributeLimits.id(ResourceArgument.getAttribute(ctx, "attribute"));
        if (!AttributeLimits.overridable(id)) {
            throw ERROR_LOCKED.create(id);
        }
        return id;
    }

    private static void save(CommandContext<CommandSourceStack> ctx) {
        BetterCommandsConfig.get().save();
        AttributeSync.apply(ctx.getSource().getServer());
    }

    private static int feedback(CommandContext<CommandSourceStack> ctx, Identifier id) {
        AttributeRange range = AttributeLimits.serverLimitsById().get(id);
        String text = "bettercommands attribute " + id + " = " + (range == null ? "vanilla" : format(range));
        ctx.getSource().sendSuccess(() -> Component.literal(text), true);
        return 1;
    }

    private static String format(AttributeRange range) {
        return number(range.min()) + " to " + number(range.max());
    }

    private static String number(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1.0E15 ? Long.toString((long) value) : Double.toString(value);
    }
}
