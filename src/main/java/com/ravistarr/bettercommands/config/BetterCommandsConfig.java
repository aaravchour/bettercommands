package com.ravistarr.bettercommands.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ravistarr.bettercommands.BetterCommandsMod;
import com.ravistarr.bettercommands.attribute.AttributeLimits;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The mod's single settings file, {@code config/bettercommands.json}.
 *
 * <p>On first load, settings from the two pre-merge files
 * ({@code bettereffectcommand.json} and {@code betterenchantcommand.json}) are
 * carried over and those files are renamed with a {@code .migrated} suffix.
 */
public final class BetterCommandsConfig {
    static final String FILE_NAME = "bettercommands.json";
    static final String LEGACY_EFFECT_FILE = "bettereffectcommand.json";
    static final String LEGACY_ENCHANT_FILE = "betterenchantcommand.json";
    static final String MIGRATED_SUFFIX = ".migrated";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static BetterCommandsConfig instance;

    /** How enchantment levels and effect amplifiers are written in tooltips and the HUD. */
    public NumeralStyle numeralStyle = NumeralStyle.ROMAN;
    public Enchantments enchantments = new Enchantments();
    public AttributeSettings attributes = new AttributeSettings();
    public GiveSettings give = new GiveSettings();
    public ExecuteSettings execute = new ExecuteSettings();
    public LocateSettings locate = new LocateSettings();
    public UsabilitySettings usability = new UsabilitySettings();

    /** Settings for the features that make all commands easier to use. */
    public static final class UsabilitySettings {
        public static final int MAX_UNDO_STEPS_CEILING = 100;
        public static final int MAX_UNDO_BLOCKS_CEILING = 10_000_000;

        /** "Did you mean ...?" hints for mistyped names, with a click to fix the command. */
        public boolean didYouMean = true;
        /** Accept pre-26.4 game rule names such as keepInventory. */
        public boolean oldGameRuleNames = true;
        /** Durations like 5m or 1h30m in /effect give and /weather. */
        public boolean timeUnits = true;
        /** Click /data get results to copy them; examples in /help. */
        public boolean clickableResults = true;
        public boolean helpExamples = true;
        /** How many /fill, /clone and /setblock commands each player can undo. 0 turns undo off. */
        public int undoSteps = 10;
        /** Largest edit (in blocks) that is saved for undo. */
        public int undoMaxBlocks = 1_000_000;
        /** Ask players to run risky commands twice: /kill on other players or many entities, big /fill. */
        public boolean confirmRiskyCommands = true;
        public int confirmKillAbove = 50;
        public int confirmFillAbove = 50_000;

        public int undoLimit() { return Math.clamp(undoSteps, 0, MAX_UNDO_STEPS_CEILING); }
        public int undoBlockLimit() { return Math.clamp(undoMaxBlocks, 1, MAX_UNDO_BLOCKS_CEILING); }
    }

    /**
     * Settings for {@code /locate}. Each kind of search has a default range (used when the command
     * gives none) and a most-allowed range (for the optional range argument). Neither goes below
     * vanilla's range, and both stay under hard ceilings.
     */
    public static final class LocateSettings {
        public static final int VANILLA_STRUCTURE_RADIUS = 100;
        public static final int VANILLA_BIOME_RADIUS = 6400;
        public static final int VANILLA_POI_RADIUS = 256;
        public static final int STRUCTURE_CEILING = 500;
        public static final int BIOME_CEILING = 50_000;
        public static final int POI_CEILING = 2048;

        public boolean enabled = true;
        /** Biome searches typed by players run on a background thread and report when done. */
        public boolean biomeSearchInBackground = true;
        /** Structure search range, in the structure placement grid's steps (vanilla: 100). */
        public int structureRadius = VANILLA_STRUCTURE_RADIUS;
        public int maxStructureRadius = 300;
        /** Biome search range in blocks (vanilla: 6400). */
        public int biomeRadius = VANILLA_BIOME_RADIUS;
        public int maxBiomeRadius = 25_600;
        /** Point-of-interest search range in blocks (vanilla: 256). */
        public int poiRadius = VANILLA_POI_RADIUS;
        public int maxPoiRadius = 1024;

        public int maxStructure() { return Math.clamp(maxStructureRadius, VANILLA_STRUCTURE_RADIUS, STRUCTURE_CEILING); }
        public int maxBiome() { return Math.clamp(maxBiomeRadius, VANILLA_BIOME_RADIUS, BIOME_CEILING); }
        public int maxPoi() { return Math.clamp(maxPoiRadius, VANILLA_POI_RADIUS, POI_CEILING); }
        public int structure() { return Math.clamp(structureRadius, VANILLA_STRUCTURE_RADIUS, maxStructure()); }
        public int biome() { return Math.clamp(biomeRadius, VANILLA_BIOME_RADIUS, maxBiome()); }
        public int poi() { return Math.clamp(poiRadius, VANILLA_POI_RADIUS, maxPoi()); }
    }

    /**
     * Settings for {@code /execute}. Vanilla compares at most 32768 blocks in {@code if|unless blocks};
     * with this module on, that limit follows the {@code max_block_modifications} game rule (like
     * /fill and /clone) unless {@link #maxBlocksCompared} sets one. Never stricter than vanilla.
     */
    public static final class ExecuteSettings {
        public static final int VANILLA_MAX_BLOCKS = 32768;
        public static final int MAX_BLOCKS_CEILING = 100_000_000;

        /** Turns on the raised block limit and the extra if/unless conditions. */
        public boolean enabled = true;
        /** Most blocks {@code if|unless blocks} compares. 0 follows the max_block_modifications game rule. */
        public int maxBlocksCompared = 0;

        /** The block limit to use, given the world's max_block_modifications value. */
        public int blocksLimit(int gameRule) {
            if (!enabled) {
                return VANILLA_MAX_BLOCKS;
            }
            int chosen = maxBlocksCompared > 0 ? Math.min(maxBlocksCompared, MAX_BLOCKS_CEILING) : gameRule;
            return Math.max(VANILLA_MAX_BLOCKS, chosen);
        }
    }

    /**
     * Settings for {@code /give}. Vanilla refuses more than 100 stacks; these replace that cap.
     * The effective cap is never lower than vanilla's.
     */
    public static final class GiveSettings {
        public static final int MAX_TOTAL_CEILING = 10_000_000;
        public static final int MAX_DROPS_CEILING = 4096;

        public boolean enabled = true;
        /** Most items one /give may hand to each player. */
        public int maxTotalCount = 100_000;
        /** Pack what doesn't fit in the inventory into shulker boxes of 27 stacks. */
        public boolean packIntoShulkerBoxes = true;
        /** Most item entities one /give may drop per player (boxes when packing, stacks otherwise). */
        public int maxDropsPerPlayer = 128;

        public int totalLimit() { return Math.clamp(maxTotalCount, 1, MAX_TOTAL_CEILING); }
        public int dropLimit() { return Math.clamp(maxDropsPerPlayer, 1, MAX_DROPS_CEILING); }
    }

    /**
     * Settings for {@code /attribute}: per-attribute ranges that replace vanilla's caps.
     * A missing min or max keeps vanilla's bound. Values are kept within hard safety ceilings.
     */
    public static final class AttributeSettings {
        public boolean enabled = true;
        public Map<String, Limit> limits = defaultLimits();

        public static Map<String, Limit> defaultLimits() {
            Map<String, Limit> map = new LinkedHashMap<>();
            AttributeLimits.PRESETS.forEach((id, preset) ->
                map.put(id.toString(), new Limit(preset.defaults().min(), preset.defaults().max())));
            return map;
        }
    }

    public static final class Limit {
        public Double min;
        public Double max;

        public Limit() {
        }

        public Limit(Double min, Double max) {
            this.min = min;
            this.max = max;
        }
    }

    /** Settings for the {@code /enchant} module. Limits are workload budgets, not caps on stored levels. */
    public static final class Enchantments {
        public boolean removeAnvilCostLimit = false;
        public boolean forceEnchantAnyItem = true;
        public int maxEffectRadius = 64;
        public int maxProjectiles = 257;
        public int maxEnchantedDrops = 4096;
        public double maxMovementMultiplier = 16;
        public double maxEnchantmentImpulse = 64;
        /** Extra modded numeric attributes to extend; probabilities should not be listed. */
        public List<String> additionalNumericAttributes = new ArrayList<>();

        public int effectRadiusLimit() { return Math.clamp(maxEffectRadius, 16, 256); }
        public int projectileLimit() { return Math.clamp(maxProjectiles, 3, 4096); }
        public int enchantedDropLimit() { return Math.clamp(maxEnchantedDrops, 64, 65536); }
        public double movementLimit() { return Double.isFinite(maxMovementMultiplier) ? Math.clamp(maxMovementMultiplier, 1, 64) : 16; }
        public double impulseLimit() { return Double.isFinite(maxEnchantmentImpulse) ? Math.clamp(maxEnchantmentImpulse, 4, 256) : 64; }
    }

    public static synchronized BetterCommandsConfig get() {
        if (instance == null) {
            instance = loadOrMigrate(FabricLoader.getInstance().getConfigDir());
        }
        return instance;
    }

    public static Enchantments enchantments() {
        return get().enchantments;
    }

    public static AttributeSettings attributes() {
        return get().attributes;
    }

    public static GiveSettings give() {
        return get().give;
    }

    public static ExecuteSettings execute() {
        return get().execute;
    }

    public static LocateSettings locate() {
        return get().locate;
    }

    public static UsabilitySettings usability() {
        return get().usability;
    }

    public NumeralStyle numeralStyle() {
        return numeralStyle == null ? NumeralStyle.ROMAN : numeralStyle;
    }

    public synchronized void save() {
        save(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
    }

    synchronized void save(Path path) {
        sanitize();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this));
        } catch (IOException exception) {
            BetterCommandsMod.LOGGER.error("Unable to save {}", path, exception);
        }
    }

    void sanitize() {
        numeralStyle = numeralStyle();
        if (enchantments == null) {
            enchantments = new Enchantments();
        }
        if (enchantments.additionalNumericAttributes == null) {
            enchantments.additionalNumericAttributes = new ArrayList<>();
        }
        if (attributes == null) {
            attributes = new AttributeSettings();
        }
        if (attributes.limits == null) {
            attributes.limits = AttributeSettings.defaultLimits();
        }
        if (give == null) {
            give = new GiveSettings();
        }
        if (execute == null) {
            execute = new ExecuteSettings();
        }
        if (locate == null) {
            locate = new LocateSettings();
        }
        if (usability == null) {
            usability = new UsabilitySettings();
        }
    }

    /** Loads {@code bettercommands.json}, or builds it from the legacy files on first run. */
    static BetterCommandsConfig loadOrMigrate(Path directory) {
        Path path = directory.resolve(FILE_NAME);
        if (Files.exists(path)) {
            return load(path);
        }
        BetterCommandsConfig config = migrate(directory);
        config.save(path);
        return config;
    }

    static BetterCommandsConfig load(Path path) {
        try {
            BetterCommandsConfig loaded = GSON.fromJson(Files.readString(path), BetterCommandsConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                return loaded;
            }
        } catch (Exception exception) {
            BetterCommandsMod.LOGGER.warn("Unable to read {}; using defaults", path, exception);
        }
        BetterCommandsConfig defaults = new BetterCommandsConfig();
        defaults.sanitize();
        return defaults;
    }

    private static BetterCommandsConfig migrate(Path directory) {
        BetterCommandsConfig config = new BetterCommandsConfig();
        Path enchantFile = directory.resolve(LEGACY_ENCHANT_FILE);
        Path effectFile = directory.resolve(LEGACY_EFFECT_FILE);

        JsonObject enchant = readLegacy(enchantFile);
        if (enchant != null) {
            Enchantments migrated = GSON.fromJson(enchant, Enchantments.class);
            if (migrated != null) {
                config.enchantments = migrated;
            }
            if (enchant.has("useArabicNumerals") && enchant.get("useArabicNumerals").getAsBoolean()) {
                config.numeralStyle = NumeralStyle.ARABIC;
            }
        }

        // The effect module owned the numeral setting first, so it wins when both files exist.
        JsonObject effect = readLegacy(effectFile);
        if (effect != null && effect.has("numeralStyle")) {
            try {
                config.numeralStyle = NumeralStyle.valueOf(effect.get("numeralStyle").getAsString());
            } catch (RuntimeException ignored) {
                // Unknown value: keep what the enchant file or the default gave.
            }
        }

        retire(enchantFile, enchant != null);
        retire(effectFile, effect != null);
        config.sanitize();
        return config;
    }

    private static JsonObject readLegacy(Path file) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            JsonObject object = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            BetterCommandsMod.LOGGER.info("Migrating settings from {}", file.getFileName());
            return object;
        } catch (Exception exception) {
            BetterCommandsMod.LOGGER.warn("Ignoring unreadable legacy config {}", file, exception);
            return null;
        }
    }

    private static void retire(Path file, boolean migrated) {
        if (!migrated) {
            return;
        }
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + MIGRATED_SUFFIX), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            BetterCommandsMod.LOGGER.warn("Unable to rename legacy config {}", file, exception);
        }
    }
}
