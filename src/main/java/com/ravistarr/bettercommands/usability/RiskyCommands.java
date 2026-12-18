package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Asks a player to run a risky command twice: {@code /kill} that hits other players or many
 * entities, and a very big {@code /fill}. Only commands a player types are checked; functions and
 * command blocks run as before.
 */
public final class RiskyCommands {
    private static final long CONFIRM_WINDOW_MS = 10_000;

    private record Pending(String command, long at) {
    }

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    private RiskyCommands() {
    }

    public static void checkKill(CommandSourceStack source, Collection<? extends Entity> targets)
        throws CommandSyntaxException {
        long others = targets.stream().filter(e -> e instanceof ServerPlayer && e != source.getEntity()).count();
        int above = BetterCommandsConfig.usability().confirmKillAbove;
        if (others > 0 || targets.size() > above) {
            String players = others == 0 ? "" : ", including " + others + (others == 1 ? " other player" : " other players");
            confirm(source, "This would kill " + targets.size() + (targets.size() == 1 ? " entity" : " entities")
                + players + ".");
        }
    }

    public static void checkFill(CommandSourceStack source, BoundingBox region) throws CommandSyntaxException {
        long volume = (long) region.getXSpan() * region.getYSpan() * region.getZSpan();
        int limit = source.getLevel().getGameRules().get(GameRules.MAX_BLOCK_MODIFICATIONS);
        // Above the game rule vanilla refuses anyway; don't ask for a confirmation that leads nowhere.
        if (volume > BetterCommandsConfig.usability().confirmFillAbove && volume <= limit) {
            confirm(source, "This would change up to " + volume + " blocks.");
        }
    }

    private static void confirm(CommandSourceStack source, String warning) throws CommandSyntaxException {
        String command = DidYouMean.CURRENT_COMMAND.get();
        if (!BetterCommandsConfig.usability().confirmRiskyCommands || command == null
            || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = Util.getMillis();
        Pending previous = PENDING.get(player.getUUID());
        if (previous != null && previous.command().equals(command) && now - previous.at() < CONFIRM_WINDOW_MS) {
            PENDING.remove(player.getUUID());
            return;
        }
        PENDING.put(player.getUUID(), new Pending(command, now));
        throw new SimpleCommandExceptionType(Component.literal(warning).withStyle(ChatFormatting.GOLD)
            .append(Component.literal(" Run the same command again within 10 seconds to confirm.")
                .withStyle(ChatFormatting.YELLOW))).create();
    }
}
