package com.ravistarr.bettereffectcommand;

import com.ravistarr.bettereffectcommand.config.BetterEffectCommandConfig;
import com.ravistarr.bettereffectcommand.config.BetterEffectCommandConfigScreen;
import com.ravistarr.bettereffectcommand.config.NumeralStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

public final class EffectClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        BetterEffectCommandConfig config = BetterEffectCommandConfig.get();
        config.numeralStyle = NumeralStyle.ROMAN;
        try (var world = context.worldBuilder().create()) {
            context.setScreen(() -> new BetterEffectCommandConfigScreen(null));
            context.waitForScreen(BetterEffectCommandConfigScreen.class);

            context.clickScreenButton("config.bettereffectcommand.numeral_style");
            context.waitTick();
            require(config.numeralStyle() == NumeralStyle.ARABIC, "Numeral selector did not choose Arabic");
            context.takeScreenshot("bettereffectcommand-settings-arabic");

            context.clickScreenButton("config.bettereffectcommand.numeral_style");
            context.waitTick();
            require(config.numeralStyle() == NumeralStyle.ROMAN, "Numeral selector did not return to Roman");
            context.takeScreenshot("bettereffectcommand-settings-roman");

            context.clickScreenButton("gui.done");
            context.waitForScreen(null);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
