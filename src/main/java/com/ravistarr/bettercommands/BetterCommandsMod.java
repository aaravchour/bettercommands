package com.ravistarr.bettercommands;

import com.ravistarr.bettercommands.attribute.AttributeSync;
import com.ravistarr.bettercommands.command.BetterCommandsCommand;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BetterCommandsMod implements ModInitializer {
    public static final String MOD_ID = "bettercommands";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Namespace the pre-merge effect mod used for attribute modifier IDs saved on entities.
     * Never change it, or existing worlds keep stale modifiers. (Other saved keys that must stay
     * as-is: {@code bettereffectcommand_trial_omen_amplifier} and {@code betterenchantcommand:piercing}.)
     */
    public static final String LEGACY_EFFECT_NAMESPACE = "bettereffectcommand";

    @Override
    public void onInitialize() {
        AttributeSync.register();
        BetterCommandsCommand.register();
        LOGGER.info("Loaded: /enchant, /effect, /attribute and /give improvements");
    }
}
