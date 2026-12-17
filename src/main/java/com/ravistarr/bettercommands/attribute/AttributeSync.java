package com.ravistarr.bettercommands.attribute;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Loads the limits when a server starts and keeps modded clients in step with them. */
public final class AttributeSync {
    private AttributeSync() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(AttributeLimitsPayload.TYPE, AttributeLimitsPayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> AttributeLimits.reloadFromConfig());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> send(handler.player));
    }

    /** Re-reads the config, recomputes every loaded entity and re-syncs every player. */
    public static void apply(MinecraftServer server) {
        AttributeLimits.reloadFromConfig();
        AttributeLimits.refresh(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            send(player);
        }
    }

    private static void send(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, AttributeLimitsPayload.TYPE)) {
            ServerPlayNetworking.send(player, new AttributeLimitsPayload(AttributeLimits.serverLimitsById()));
        }
    }
}
