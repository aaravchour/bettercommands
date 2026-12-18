package com.ravistarr.bettercommands.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.LocateSettings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /bettercommands locate ...}: the /locate settings. Ranges show the value in effect. */
final class BetterCommandsLocateSettingsCommand {
    private BetterCommandsLocateSettingsCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return literal("locate")
            .then(toggle("enabled", s -> s.enabled, (s, v) -> s.enabled = v))
            .then(toggle("biomeSearchInBackground", s -> s.biomeSearchInBackground,
                (s, v) -> s.biomeSearchInBackground = v))
            .then(range("structureRadius", LocateSettings.STRUCTURE_CEILING, LocateSettings::structure,
                (s, v) -> s.structureRadius = v))
            .then(range("maxStructureRadius", LocateSettings.STRUCTURE_CEILING, LocateSettings::maxStructure,
                (s, v) -> s.maxStructureRadius = v))
            .then(range("biomeRadius", LocateSettings.BIOME_CEILING, LocateSettings::biome,
                (s, v) -> s.biomeRadius = v))
            .then(range("maxBiomeRadius", LocateSettings.BIOME_CEILING, LocateSettings::maxBiome,
                (s, v) -> s.maxBiomeRadius = v))
            .then(range("poiRadius", LocateSettings.POI_CEILING, LocateSettings::poi,
                (s, v) -> s.poiRadius = v))
            .then(range("maxPoiRadius", LocateSettings.POI_CEILING, LocateSettings::maxPoi,
                (s, v) -> s.maxPoiRadius = v));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> toggle(String name,
                                                                    Function<LocateSettings, Boolean> getter,
                                                                    BiConsumer<LocateSettings, Boolean> setter) {
        return literal(name)
            .executes(ctx -> set(ctx.getSource(), name, setter, !getter.apply(BetterCommandsConfig.locate()), null))
            .then(argument("value", BooleanArgument.bool())
                .executes(ctx -> set(ctx.getSource(), name, setter, BooleanArgument.getBool(ctx, "value"), null)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> range(String name, int ceiling,
                                                                   ToIntFunction<LocateSettings> effective,
                                                                   BiConsumer<LocateSettings, Integer> setter) {
        return literal(name)
            .executes(ctx -> {
                feedback(ctx.getSource(), name, effective.applyAsInt(BetterCommandsConfig.locate()));
                return 1;
            })
            .then(argument("value", IntegerArgument.integer(1, ceiling))
                .executes(ctx -> set(ctx.getSource(), name, setter, IntegerArgument.getInteger(ctx, "value"),
                    effective)));
    }

    private static <T> int set(CommandSourceStack source, String name, BiConsumer<LocateSettings, T> setter, T value,
                               ToIntFunction<LocateSettings> effective) {
        setter.accept(BetterCommandsConfig.locate(), value);
        BetterCommandsConfig.get().save();
        // Ranges are kept between vanilla's and the maximum, so report what will actually be used.
        feedback(source, name, effective == null ? value : effective.applyAsInt(BetterCommandsConfig.locate()));
        return 1;
    }

    private static void feedback(CommandSourceStack source, String name, Object value) {
        source.sendSuccess(() -> Component.literal("bettercommands locate " + name + " = " + value), true);
    }
}
