package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Undo for {@code /fill}, {@code /clone} and {@code /setblock}. Before one of them changes blocks for
 * a player, the blocks it may change are saved; {@code /bettercommands undo} puts them back. Each
 * player keeps their own few most recent edits, in memory only.
 */
public final class UndoHistory {
    private static final int RESTORE_FLAGS = Block.UPDATE_ALL | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS
        | Block.UPDATE_SUPPRESS_DROPS;
    private static final SimpleCommandExceptionType NOTHING = new SimpleCommandExceptionType(
        Component.literal("Nothing to undo. Undo covers /fill, /clone and /setblock you ran."));
    private static final SimpleCommandExceptionType OFF = new SimpleCommandExceptionType(
        Component.literal("Undo is turned off (/bettercommands usability undoSteps)"));

    /** One saved region. */
    public record Region(ResourceKey<Level> level, BoundingBox box) {
    }

    private record SavedBlock(BlockPos pos, BlockState state, @Nullable CompoundTag blockEntity) {
    }

    /** One level's saved blocks. */
    private record Part(ResourceKey<Level> level, List<SavedBlock> blocks) {
    }

    /** One command's saved blocks: one part, or two for a /clone between regions. */
    private record Edit(String command, List<Part> parts) {
    }

    private static final Map<UUID, Deque<Edit>> HISTORY = new ConcurrentHashMap<>();
    /** Saved at the start of a command, kept only if it finishes. */
    private static final ThreadLocal<Edit> PENDING = new ThreadLocal<>();

    private UndoHistory() {
    }

    /** Saves the regions a command is about to change, if a player is running it. */
    public static void before(CommandSourceStack source, List<Region> regions) {
        PENDING.remove();
        int limit = BetterCommandsConfig.usability().undoLimit();
        if (limit == 0 || !(source.getEntity() instanceof ServerPlayer)) {
            return;
        }
        long volume = regions.stream()
            .mapToLong(r -> (long) r.box().getXSpan() * r.box().getYSpan() * r.box().getZSpan()).sum();
        int maxBlocks = BetterCommandsConfig.usability().undoBlockLimit();
        if (volume > maxBlocks) {
            source.sendSuccess(() -> Component.literal("This edit is too big to undo (" + volume
                + " blocks; the limit is " + maxBlocks + ").").withStyle(ChatFormatting.GRAY), false);
            return;
        }
        MinecraftServer server = source.getServer();
        HolderLookup.Provider registries = server.registryAccess();
        List<Part> parts = new ArrayList<>();
        for (Region region : regions) {
            ServerLevel level = server.getLevel(region.level());
            if (level == null) {
                continue;
            }
            List<SavedBlock> blocks = new ArrayList<>();
            BoundingBox box = region.box();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(),
                box.maxX(), box.maxY(), box.maxZ())) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                blocks.add(new SavedBlock(pos.immutable(), level.getBlockState(pos),
                    blockEntity == null ? null : blockEntity.saveWithFullMetadata(registries)));
            }
            parts.add(new Part(region.level(), blocks));
        }
        String command = DidYouMean.CURRENT_COMMAND.get();
        PENDING.set(new Edit(command == null ? "your last edit" : "/" + command, parts));
    }

    /** Keeps what {@link #before} saved, now that the command has finished. */
    public static void after(CommandSourceStack source) {
        Edit edit = PENDING.get();
        PENDING.remove();
        if (edit == null || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Deque<Edit> history = HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        synchronized (history) {
            history.push(edit);
            while (history.size() > BetterCommandsConfig.usability().undoLimit()) {
                history.removeLast();
            }
        }
    }

    /** Puts back the blocks from the player's most recent edit. */
    public static int undo(CommandSourceStack source) throws CommandSyntaxException {
        if (BetterCommandsConfig.usability().undoLimit() == 0) {
            throw OFF.create();
        }
        ServerPlayer player = source.getPlayerOrException();
        Deque<Edit> history = HISTORY.get(player.getUUID());
        Edit edit = null;
        if (history != null) {
            synchronized (history) {
                edit = history.poll();
            }
        }
        if (edit == null) {
            throw NOTHING.create();
        }
        HolderLookup.Provider registries = source.getServer().registryAccess();
        int restored = 0;
        // Restore in reverse, so where a /clone's regions overlap the older contents win.
        for (Part part : edit.parts().reversed()) {
            ServerLevel level = source.getServer().getLevel(part.level());
            if (level == null) {
                continue;
            }
            for (SavedBlock block : part.blocks()) {
                if (!level.getBlockState(block.pos()).equals(block.state())) {
                    level.setBlock(block.pos(), block.state(), RESTORE_FLAGS);
                }
                if (block.blockEntity() != null) {
                    BlockEntity blockEntity = level.getBlockEntity(block.pos());
                    if (blockEntity != null) {
                        blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries,
                            block.blockEntity()));
                        blockEntity.setChanged();
                        level.sendBlockUpdated(block.pos(), block.state(), block.state(), Block.UPDATE_ALL);
                    }
                }
                restored++;
            }
        }
        int count = restored;
        String what = edit.command();
        source.sendSuccess(() -> Component.literal("Undid " + what + " (" + count + " blocks restored)"), true);
        return count;
    }
}
