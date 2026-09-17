package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Server-side settings for the enchantment module, mirroring
 * config/betterenchantcommand.json. Returns the built nodes so the
 * registrar can nest them under /bettercommands.
 */
final class BetterCommandsEnchantSettingsCommand {
    private BetterCommandsEnchantSettingsCommand() {
    }

    static java.util.List<CommandNode<CommandSourceStack>> nodes() {
        List<CommandNode<CommandSourceStack>> nodes = new java.util.ArrayList<>();
        LiteralArgumentBuilder<CommandSourceStack> enchant = literal("enchant")
            .then(toggle("removeAnvilCostLimit",
                BetterEnchantCommandConfig.get().removeAnvilCostLimit,
                (config, value) -> config.removeAnvilCostLimit = value))
            .then(toggle("forceEnchantAnyItem",
                BetterEnchantCommandConfig.get().forceEnchantAnyItem,
                (config, value) -> config.forceEnchantAnyItem = value))
            .then(intSetting("maxEffectRadius", 16, 256,
                config -> config.effectRadiusLimit(),
                (config, value) -> config.maxEffectRadius = value))
            .then(intSetting("maxProjectiles", 3, 4096,
                config -> config.projectileLimit(),
                (config, value) -> config.maxProjectiles = value))
            .then(intSetting("maxEnchantedDrops", 64, 65536,
                config -> config.enchantedDropLimit(),
                (config, value) -> config.maxEnchantedDrops = value))
            .then(doubleSetting("maxMovementMultiplier", 1, 64,
                config -> config.movementLimit(),
                (config, value) -> config.maxMovementMultiplier = value))
            .then(doubleSetting("maxEnchantmentImpulse", 4, 256,
                config -> config.impulseLimit(),
                (config, value) -> config.maxEnchantmentImpulse = value));
        nodes.add(enchant.build());
        return nodes;
    }

    private interface BooleanSetter {
        void accept(BetterEnchantCommandConfig config, boolean value);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> toggle(String name, boolean ignoredCurrent, BooleanSetter setter) {
        return literal(name)
            .executes(ctx -> {
                BetterEnchantCommandConfig config = BetterEnchantCommandConfig.get();
                boolean current = read(name);
                setter.accept(config, !current);
                config.save();
                feedback(ctx.getSource(), name, !current);
                return 1;
            })
            .then(argument("value", BoolArgumentType.bool()).executes(ctx -> {
                boolean value = BoolArgumentType.getBool(ctx, "value");
                setter.accept(BetterEnchantCommandConfig.get(), value);
                BetterEnchantCommandConfig.get().save();
                feedback(ctx.getSource(), name, value);
                return 1;
            }));
    }

    private static boolean read(String name) {
        BetterEnchantCommandConfig config = BetterEnchantCommandConfig.get();
        return switch (name) {
            case "removeAnvilCostLimit" -> config.removeAnvilCostLimit;
            case "forceEnchantAnyItem" -> config.forceEnchantAnyItem;
            default -> false;
        };
    }

    private interface IntGetter {
        int get(BetterEnchantCommandConfig config);
    }

    private interface IntSetter {
        void accept(BetterEnchantCommandConfig config, int value);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> intSetting(String name, int min, int max, IntGetter getter, IntSetter setter) {
        return literal(name)
            .executes(ctx -> {
                feedback(ctx.getSource(), name, getter.get(BetterEnchantCommandConfig.get()));
                return 1;
            })
            .then(argument("value", IntegerArgumentType.integer(min, max)).executes(ctx -> {
                int value = IntegerArgumentType.getInteger(ctx, "value");
                BetterEnchantCommandConfig config = BetterEnchantCommandConfig.get();
                setter.accept(config, value);
                config.save();
                feedback(ctx.getSource(), name, value);
                return 1;
            }));
    }

    private interface DoubleGetter {
        double get(BetterEnchantCommandConfig config);
    }

    private interface DoubleSetter {
        void accept(BetterEnchantCommandConfig config, double value);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> doubleSetting(String name, double min, double max, DoubleGetter getter, DoubleSetter setter) {
        return literal(name)
            .executes(ctx -> {
                feedback(ctx.getSource(), name, getter.get(BetterEnchantCommandConfig.get()));
                return 1;
            })
            .then(argument("value", DoubleArgumentType.doubleArg(min, max)).executes(ctx -> {
                double value = DoubleArgumentType.getDouble(ctx, "value");
                BetterEnchantCommandConfig config = BetterEnchantCommandConfig.get();
                setter.accept(config, value);
                config.save();
                feedback(ctx.getSource(), name, value);
                return 1;
            }));
    }

    private static void feedback(CommandSourceStack source, String name, Object value) {
        source.sendSuccess(
            () -> Component.literal("bettercommands enchant " + name + " = " + value),
            true
        );
    }
}
