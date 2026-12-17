package com.ravistarr.bettercommands.client;

import com.ravistarr.bettercommands.attribute.AttributeLimits;
import com.ravistarr.bettercommands.attribute.AttributeLimitsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

import java.util.Map;

public final class BetterCommandsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AttributeLimits.setClientThreadCheck(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft != null && minecraft.isSameThread();
        });
        ClientPlayNetworking.registerGlobalReceiver(AttributeLimitsPayload.TYPE, (payload, context) -> {
            AttributeLimits.applyFromServer(payload.limits());
            if (context.client().level != null) {
                AttributeLimits.refresh(context.client().level.entitiesForRendering());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AttributeLimits.applyFromServer(Map.of()));
    }
}
