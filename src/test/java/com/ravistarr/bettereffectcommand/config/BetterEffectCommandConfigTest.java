package com.ravistarr.bettereffectcommand.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class BetterEffectCommandConfigTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void nullNumeralStyleFallsBackToRoman() {
        BetterEffectCommandConfig config = new BetterEffectCommandConfig();
        config.numeralStyle = null;

        config.sanitize();

        assertEquals(NumeralStyle.ROMAN, config.numeralStyle);
    }

    @Test
    void jsonRoundTripPreservesNumeralStyle() {
        Path path = temporaryDirectory.resolve("bettereffectcommand.json");
        BetterEffectCommandConfig config = new BetterEffectCommandConfig();
        config.numeralStyle = NumeralStyle.ARABIC;

        config.save(path);
        BetterEffectCommandConfig loaded = BetterEffectCommandConfig.load(path);

        assertEquals(NumeralStyle.ARABIC, loaded.numeralStyle());
    }

    @Test
    void legacyLocalGameplayFieldsAreIgnoredAndRemovedOnSave() throws IOException {
        Path path = temporaryDirectory.resolve("bettereffectcommand.json");
        Files.writeString(
            path,
            "{\"numeralStyle\":\"ARABIC\",\"maxMovementAmplifier\":0,\"maxExtraRewardRolls\":16}"
        );

        BetterEffectCommandConfig loaded = BetterEffectCommandConfig.load(path);
        loaded.save(path);

        String saved = Files.readString(path);
        assertEquals(NumeralStyle.ARABIC, loaded.numeralStyle());
        assertFalse(saved.contains("maxMovementAmplifier"));
        assertFalse(saved.contains("maxExtraRewardRolls"));
    }

    @Test
    void malformedJsonFallsBackToSafeDefaults() throws IOException {
        Path path = temporaryDirectory.resolve("bettereffectcommand.json");
        Files.writeString(path, "{not valid json");

        BetterEffectCommandConfig loaded = BetterEffectCommandConfig.load(path);

        assertEquals(NumeralStyle.ROMAN, loaded.numeralStyle());
    }
}
