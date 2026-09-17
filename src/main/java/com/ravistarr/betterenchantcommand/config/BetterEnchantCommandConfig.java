package com.ravistarr.betterenchantcommand.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class BetterEnchantCommandConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("betterenchantcommand.json");

    private static BetterEnchantCommandConfig instance;

    public boolean removeAnvilCostLimit = false;

    public boolean forceEnchantAnyItem = true;

    public boolean useArabicNumerals = false;

    /** Work limits, not limits on the level stored on an item. */
    public int maxEffectRadius = 64;
    public int maxProjectiles = 257;
    public int maxEnchantedDrops = 4096;
    public double maxMovementMultiplier = 16;
    public double maxEnchantmentImpulse = 64;
    /** Additional modded numeric attributes to extend; probabilities should not be included. */
    public java.util.List<String> additionalNumericAttributes = new java.util.ArrayList<>();
    public double impulseLimit() { return Double.isFinite(maxEnchantmentImpulse) ? Math.clamp(maxEnchantmentImpulse, 4, 256) : 64; }
    public double movementLimit() { return Double.isFinite(maxMovementMultiplier) ? Math.clamp(maxMovementMultiplier, 1, 64) : 16; }

    public int effectRadiusLimit() { return Math.clamp(maxEffectRadius, 16, 256); }
    public int projectileLimit() { return Math.clamp(maxProjectiles, 3, 4096); }
    public int enchantedDropLimit() { return Math.clamp(maxEnchantedDrops, 64, 65536); }

    public static BetterEnchantCommandConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public void save() {
        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static BetterEnchantCommandConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                BetterEnchantCommandConfig config = GSON.fromJson(json, BetterEnchantCommandConfig.class);
                if (config != null) {
                    return config;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        BetterEnchantCommandConfig config = new BetterEnchantCommandConfig();
        config.save();
        return config;
    }
}
