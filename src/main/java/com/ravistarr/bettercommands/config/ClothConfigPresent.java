package com.ravistarr.bettercommands.config;

import net.fabricmc.loader.api.FabricLoader;

/** Detects the optional Cloth Config library once per class load. */
final class ClothConfigPresent {
    static final boolean available = FabricLoader.getInstance().isModLoaded("cloth-config");

    private ClothConfigPresent() {
    }
}
