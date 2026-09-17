package com.ravistarr.bettercommands;

import com.ravistarr.bettercommands.command.BetterCommandsCommand;
import com.ravistarr.bettereffectcommand.BetterEffectCommand;
import com.ravistarr.betterenchantcommand.BetterEnchantCommandMod;
import net.fabricmc.api.ModInitializer;

public final class BetterCommandsMod implements ModInitializer {
    @Override
    public void onInitialize() {
        BetterEffectCommand.initialize();
        new BetterEnchantCommandMod().onInitialize();
        BetterCommandsCommand.register();
    }
}
