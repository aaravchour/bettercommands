package com.ravistarr.bettereffectcommand.platform;

import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public final class ConfigDirectory {
    private ConfigDirectory() {
    }

    public static Path get() {
        return FabricLoader.getInstance().getConfigDir();
    }
}

