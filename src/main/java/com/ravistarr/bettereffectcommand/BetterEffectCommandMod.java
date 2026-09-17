package com.ravistarr.bettereffectcommand;

import net.fabricmc.api.ModInitializer;

public final class BetterEffectCommandMod implements ModInitializer {
    @Override
    public void onInitialize() {
        BetterEffectCommand.initialize();
    }
}
