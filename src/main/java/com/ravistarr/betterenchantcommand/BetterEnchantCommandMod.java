package com.ravistarr.betterenchantcommand;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BetterEnchantCommandMod implements ModInitializer {

    public static final String MOD_ID = "betterenchantcommand";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[BetterEnchantCommand] Enchantment level limits removed!");
        LOGGER.info("[BetterEnchantCommand] /enchant now supports levels up to 2,147,483,647");
        LOGGER.info("[BetterEnchantCommand] Arabic/Roman numeral display configurable");
    }
}
