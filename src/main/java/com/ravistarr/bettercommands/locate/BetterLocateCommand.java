package com.ravistarr.bettercommands.locate;

import com.google.common.base.Stopwatch;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.datafixers.util.Pair;
import com.ravistarr.bettercommands.BetterCommandsMod;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.LocateSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.ResourceOrTagArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Replaces the handlers of vanilla's {@code /locate structure|biome|poi} (Brigadier merges these
 * nodes into vanilla's) and adds an optional search range after each: configurable ranges,
 * biome searches off the server thread, and the direction to head in the result.
 */
public final class BetterLocateCommand {
    private static final int BIOME_STEP_HORIZONTAL = 32;
    private static final int BIOME_STEP_VERTICAL = 64;
    private static final SimpleCommandExceptionType RANGE_NEEDS_MODULE = new SimpleCommandExceptionType(
        Component.literal("A search range needs /bettercommands locate enabled"));
    private static final SimpleCommandExceptionType SEARCH_RUNNING = new SimpleCommandExceptionType(
        Component.literal("You already have a biome search running. Wait for it to finish."));

    private static final ExecutorService SEARCHES = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "bettercommands-locate");
        thread.setDaemon(true);
        return thread;
    });
    private static final Set<UUID> RUNNING = ConcurrentHashMap.newKeySet();

    private BetterLocateCommand() {
    }

    private interface Search {
        int run(CommandContext<CommandSourceStack> context, @Nullable Integer range) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("locate")
            .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
            .then(literal("structure").then(withRange(
                argument("structure", ResourceOrTagArgument.resourceOrTag(Registries.STRUCTURE)),
                LocateSettings.STRUCTURE_CEILING, BetterLocateCommand::structure)))
            .then(literal("biome").then(withRange(
                argument("biome", ResourceOrTagArgument.resourceOrTag(Registries.BIOME)),
                LocateSettings.BIOME_CEILING, BetterLocateCommand::biome)))
            .then(literal("poi").then(withRange(
                argument("poi", ResourceOrTagArgument.resourceOrTag(Registries.POINT_OF_INTEREST_TYPE)),
                LocateSettings.POI_CEILING, BetterLocateCommand::poi))));
    }

    private static <T> com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, T> withRange(
        com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, T> target, int ceiling, Search search) {
        return target
            .executes(ctx -> search.run(ctx, null))
            .then(argument("range", IntegerArgument.integer(1, ceiling))
                .executes(ctx -> search.run(ctx, IntegerArgument.getInteger(ctx, "range"))));
    }

    /** The range to search: the default when none is given, else the given one if it's allowed. */
    private static int range(@Nullable Integer requested, int defaultRange, int max, int vanilla, String setting)
        throws CommandSyntaxException {
        if (!BetterCommandsConfig.locate().enabled) {
            if (requested != null) {
                throw RANGE_NEEDS_MODULE.create();
            }
            return vanilla;
        }
        if (requested == null) {
            return defaultRange;
        }
        if (requested > max) {
            throw new SimpleCommandExceptionType(Component.literal("The most this server allows is " + max
                + " (/bettercommands locate " + setting + ")")).create();
        }
        return requested;
    }

    private static int structure(CommandContext<CommandSourceStack> ctx, @Nullable Integer requested)
        throws CommandSyntaxException {
        LocateSettings settings = BetterCommandsConfig.locate();
        int range = range(requested, settings.structure(), settings.maxStructure(),
            LocateSettings.VANILLA_STRUCTURE_RADIUS, "maxStructureRadius");
        ResourceOrTagArgument.Result<Structure> target = ResourceOrTagArgument.getResourceOrTag(ctx, "structure",
            Registries.STRUCTURE);
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPos.containing(source.getPosition());
        HolderSet<Structure> holders = target.unwrap().map(HolderSet::direct, named -> named);
        Stopwatch stopwatch = Stopwatch.createStarted(Util.TICKER);
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
            .findNearestMapStructure(level, holders, from, range, false);
        log(target, stopwatch);
        if (found == null) {
            throw notFound("commands.locate.structure.not_found", target, range + " steps",
                "structure", settings.maxStructure());
        }
        return show(source, target, from, found, "commands.locate.structure.success", false);
    }

    private static int poi(CommandContext<CommandSourceStack> ctx, @Nullable Integer requested)
        throws CommandSyntaxException {
        LocateSettings settings = BetterCommandsConfig.locate();
        int range = range(requested, settings.poi(), settings.maxPoi(), LocateSettings.VANILLA_POI_RADIUS,
            "maxPoiRadius");
        ResourceOrTagArgument.Result<PoiType> target = ResourceOrTagArgument.getResourceOrTag(ctx, "poi",
            Registries.POINT_OF_INTEREST_TYPE);
        CommandSourceStack source = ctx.getSource();
        BlockPos from = BlockPos.containing(source.getPosition());
        Stopwatch stopwatch = Stopwatch.createStarted(Util.TICKER);
        Optional<Pair<Holder<PoiType>, BlockPos>> found = source.getLevel().getPoiManager()
            .findClosestWithType(target, from, range, PoiManager.Occupancy.ANY);
        log(target, stopwatch);
        if (found.isEmpty()) {
            throw notFound("commands.locate.poi.not_found", target, range + " blocks", "poi", settings.maxPoi());
        }
        return show(source, target, from, found.get().swap(), "commands.locate.poi.success", false);
    }

    private static int biome(CommandContext<CommandSourceStack> ctx, @Nullable Integer requested)
        throws CommandSyntaxException {
        LocateSettings settings = BetterCommandsConfig.locate();
        int range = range(requested, settings.biome(), settings.maxBiome(), LocateSettings.VANILLA_BIOME_RADIUS,
            "maxBiomeRadius");
        ResourceOrTagArgument.Result<Biome> target = ResourceOrTagArgument.getResourceOrTag(ctx, "biome",
            Registries.BIOME);
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        BlockPos from = BlockPos.containing(source.getPosition());

        // Functions and command blocks need the result now (for "execute store"), so they search in place.
        if (settings.enabled && settings.biomeSearchInBackground && source.getEntity() instanceof ServerPlayer player) {
            if (!RUNNING.add(player.getUUID())) {
                throw SEARCH_RUNNING.create();
            }
            source.sendSuccess(() -> Component.literal("Searching for " + target.asPrintable() + " within "
                + range + " blocks...").withStyle(ChatFormatting.GRAY), false);
            Stopwatch stopwatch = Stopwatch.createStarted(Util.TICKER);
            findBiomeInBackground(level, target, from, range).whenCompleteAsync((found, error) -> {
                RUNNING.remove(player.getUUID());
                log(target, stopwatch);
                if (player.hasDisconnected()) {
                    return;
                }
                if (error != null) {
                    BetterCommandsMod.LOGGER.error("Biome search for {} failed", target.asPrintable(), error);
                    source.sendFailure(Component.literal("The biome search failed: " + error.getMessage()));
                } else if (found == null) {
                    source.sendFailure(notFoundMessage("commands.locate.biome.not_found", target, range + " blocks",
                        "biome", settings.maxBiome()));
                } else {
                    show(source, target, from, found, "commands.locate.biome.success", true);
                }
            }, level.getServer());
            return 1;
        }

        Stopwatch stopwatch = Stopwatch.createStarted(Util.TICKER);
        Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(target, from, range,
            BIOME_STEP_HORIZONTAL, BIOME_STEP_VERTICAL);
        log(target, stopwatch);
        if (found == null) {
            throw notFound("commands.locate.biome.not_found", target, range + " blocks", "biome", settings.maxBiome());
        }
        return show(source, target, from, found, "commands.locate.biome.success", true);
    }

    /**
     * Searches for a biome on a background thread. Biome lookup only samples world-generation
     * noise through its own cache, so it never touches chunks or other server-thread state.
     */
    public static CompletableFuture<@Nullable Pair<BlockPos, Holder<Biome>>> findBiomeInBackground(
        ServerLevel level, Predicate<Holder<Biome>> biome, BlockPos from, int range) {
        return CompletableFuture.supplyAsync(() -> level.findClosestBiome3d(biome, from, range,
            BIOME_STEP_HORIZONTAL, BIOME_STEP_VERTICAL), SEARCHES);
    }

    private static int show(CommandSourceStack source, ResourceOrTagArgument.Result<?> target, BlockPos from,
                            Pair<BlockPos, ? extends Holder<?>> found, String key, boolean includeY) {
        if (!BetterCommandsConfig.locate().enabled) {
            return LocateCommand.showLocateResult(source, target, from, found, key, includeY, java.time.Duration.ZERO);
        }
        return LocateResults.show(source, target, from, found, key, includeY);
    }

    private static Component notFoundMessage(String key, ResourceOrTagArgument.Result<?> target, String searched,
                                             String kind, int max) {
        var message = Component.translatableEscape(key, target.asPrintable()).copy();
        if (BetterCommandsConfig.locate().enabled) {
            message.append(" (searched " + searched + "; try /locate " + kind + " " + target.asPrintable()
                + " <range>, up to " + max + ")");
        }
        return message;
    }

    private static CommandSyntaxException notFound(String key, ResourceOrTagArgument.Result<?> target,
                                                   String searched, String kind, int max) {
        return new SimpleCommandExceptionType(notFoundMessage(key, target, searched, kind, max)).create();
    }

    private static void log(ResourceOrTagArgument.Result<?> target, Stopwatch stopwatch) {
        BetterCommandsMod.LOGGER.info("Locating {} took {} ms", target.asPrintable(),
            stopwatch.elapsed().toMillis());
    }
}
