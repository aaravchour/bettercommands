package com.ravistarr.bettercommands.config;

import com.ravistarr.bettercommands.attribute.AttributeSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;

/**
 * Saves settings from a client screen. Kept apart from {@link BetterCommandsConfigScreen}
 * so the fallback screens never load a class that refers to Cloth Config.
 */
final class ConfigApplier {
    private ConfigApplier() {
    }

    /** Saves the file and, in singleplayer, applies attribute limit changes right away. */
    static void saveAndApply() {
        BetterCommandsConfig.get().save();
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> AttributeSync.apply(server));
        }
    }
}
