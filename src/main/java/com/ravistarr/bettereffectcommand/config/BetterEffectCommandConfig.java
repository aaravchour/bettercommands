package com.ravistarr.bettereffectcommand.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ravistarr.bettereffectcommand.BetterEffectCommand;
import com.ravistarr.bettereffectcommand.platform.ConfigDirectory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BetterEffectCommandConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "bettereffectcommand.json";

    private static BetterEffectCommandConfig instance;

    public NumeralStyle numeralStyle = NumeralStyle.ROMAN;

    public static synchronized BetterEffectCommandConfig get() {
        if (instance == null) {
            Path path = configPath();
            instance = load(path);
            if (!Files.exists(path)) {
                instance.save(path);
            }
        }
        return instance;
    }

    public synchronized void save() {
        save(configPath());
    }

    synchronized void save(Path path) {
        sanitize();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this));
        } catch (IOException exception) {
            BetterEffectCommand.LOGGER.error("Unable to save {}", path, exception);
        }
    }

    public NumeralStyle numeralStyle() {
        return numeralStyle == null ? NumeralStyle.ROMAN : numeralStyle;
    }

    void sanitize() {
        numeralStyle = numeralStyle();
    }

    static BetterEffectCommandConfig load(Path path) {
        if (Files.exists(path)) {
            try {
                BetterEffectCommandConfig loaded = GSON.fromJson(Files.readString(path), BetterEffectCommandConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (Exception exception) {
                BetterEffectCommand.LOGGER.warn("Unable to read {}; using safe defaults", path, exception);
            }
        }

        BetterEffectCommandConfig defaults = new BetterEffectCommandConfig();
        defaults.sanitize();
        return defaults;
    }

    private static Path configPath() {
        return ConfigDirectory.get().resolve(FILE_NAME);
    }

}
