package com.ravistarr.bettereffectcommand;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BetterEffectCommand {
    public static final String MOD_ID = "bettereffectcommand";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static boolean initialized;

    private BetterEffectCommand() {
    }

    public static synchronized void initialize() {
        if (initialized) {
            return;
        }

        LOGGER.info("[BetterEffectCommand] Initializing full-width status effects");
        initialized = true;
    }
}
