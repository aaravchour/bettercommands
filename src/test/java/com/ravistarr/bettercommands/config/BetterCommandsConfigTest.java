package com.ravistarr.bettercommands.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BetterCommandsConfigTest {
    @TempDir
    Path dir;

    @Test
    void nullSectionsFallBackToDefaults() {
        BetterCommandsConfig config = new BetterCommandsConfig();
        config.numeralStyle = null;
        config.enchantments = null;

        config.sanitize();

        assertEquals(NumeralStyle.ROMAN, config.numeralStyle);
        assertNotNull(config.enchantments);
        assertNotNull(config.enchantments.additionalNumericAttributes);
    }

    @Test
    void jsonRoundTripPreservesValues() {
        Path path = dir.resolve(BetterCommandsConfig.FILE_NAME);
        BetterCommandsConfig config = new BetterCommandsConfig();
        config.numeralStyle = NumeralStyle.ARABIC;
        config.enchantments.maxProjectiles = 999;

        config.save(path);
        BetterCommandsConfig loaded = BetterCommandsConfig.load(path);

        assertEquals(NumeralStyle.ARABIC, loaded.numeralStyle());
        assertEquals(999, loaded.enchantments.maxProjectiles);
    }

    @Test
    void malformedJsonFallsBackToDefaults() throws IOException {
        Path path = dir.resolve(BetterCommandsConfig.FILE_NAME);
        Files.writeString(path, "{not valid json");

        BetterCommandsConfig loaded = BetterCommandsConfig.load(path);

        assertEquals(NumeralStyle.ROMAN, loaded.numeralStyle());
        assertEquals(257, loaded.enchantments.maxProjectiles);
    }

    @Test
    void limitsAreClampedToDocumentedRanges() {
        BetterCommandsConfig.Enchantments enchant = new BetterCommandsConfig.Enchantments();
        enchant.maxEffectRadius = 1_000_000;
        enchant.maxProjectiles = -5;
        enchant.maxEnchantmentImpulse = Double.NaN;

        assertEquals(256, enchant.effectRadiusLimit());
        assertEquals(3, enchant.projectileLimit());
        assertEquals(64, enchant.impulseLimit());
    }

    @Test
    void freshInstallWritesDefaultFile() {
        BetterCommandsConfig config = BetterCommandsConfig.loadOrMigrate(dir);

        assertEquals(NumeralStyle.ROMAN, config.numeralStyle());
        assertTrue(Files.exists(dir.resolve(BetterCommandsConfig.FILE_NAME)));
    }

    @Test
    void legacyFilesAreMigratedAndRetired() throws IOException {
        Files.writeString(dir.resolve(BetterCommandsConfig.LEGACY_ENCHANT_FILE),
            "{\"removeAnvilCostLimit\":true,\"maxProjectiles\":512,\"useArabicNumerals\":false}");
        Files.writeString(dir.resolve(BetterCommandsConfig.LEGACY_EFFECT_FILE),
            "{\"numeralStyle\":\"ARABIC\",\"maxMovementAmplifier\":0}");

        BetterCommandsConfig config = BetterCommandsConfig.loadOrMigrate(dir);

        assertTrue(config.enchantments.removeAnvilCostLimit);
        assertEquals(512, config.enchantments.maxProjectiles);
        assertEquals(NumeralStyle.ARABIC, config.numeralStyle());
        assertTrue(Files.exists(dir.resolve(BetterCommandsConfig.FILE_NAME)));
        assertFalse(Files.exists(dir.resolve(BetterCommandsConfig.LEGACY_ENCHANT_FILE)));
        assertFalse(Files.exists(dir.resolve(BetterCommandsConfig.LEGACY_EFFECT_FILE)));
        assertTrue(Files.exists(dir.resolve(BetterCommandsConfig.LEGACY_ENCHANT_FILE + BetterCommandsConfig.MIGRATED_SUFFIX)));

        String saved = Files.readString(dir.resolve(BetterCommandsConfig.FILE_NAME));
        assertFalse(saved.contains("maxMovementAmplifier"));
        assertFalse(saved.contains("useArabicNumerals"));
    }

    @Test
    void legacyEnchantArabicFlagMigratesWhenEffectFileAbsent() throws IOException {
        Files.writeString(dir.resolve(BetterCommandsConfig.LEGACY_ENCHANT_FILE), "{\"useArabicNumerals\":true}");

        BetterCommandsConfig config = BetterCommandsConfig.loadOrMigrate(dir);

        assertEquals(NumeralStyle.ARABIC, config.numeralStyle());
    }

    @Test
    void existingUnifiedFileIsNotOverwrittenByLegacyFiles() throws IOException {
        Files.writeString(dir.resolve(BetterCommandsConfig.FILE_NAME), "{\"numeralStyle\":\"ROMAN\"}");
        Files.writeString(dir.resolve(BetterCommandsConfig.LEGACY_EFFECT_FILE), "{\"numeralStyle\":\"ARABIC\"}");

        BetterCommandsConfig config = BetterCommandsConfig.loadOrMigrate(dir);

        assertEquals(NumeralStyle.ROMAN, config.numeralStyle());
        assertTrue(Files.exists(dir.resolve(BetterCommandsConfig.LEGACY_EFFECT_FILE)));
    }
}
