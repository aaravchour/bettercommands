package com.ravistarr.bettercommands;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.DisplaySettingsScreen;
import com.ravistarr.bettercommands.config.NumeralStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

public final class DisplayClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        config.numeralStyle = NumeralStyle.ROMAN;
        try (var world = context.worldBuilder().create()) {
            context.setScreen(() -> new DisplaySettingsScreen(null));
            context.waitForScreen(DisplaySettingsScreen.class);

            context.clickScreenButton("config.bettercommands.numeralStyle");
            context.waitTick();
            require(config.numeralStyle() == NumeralStyle.ARABIC, "Numeral selector did not choose Arabic");
            context.takeScreenshot("bettercommands-display-arabic");

            context.clickScreenButton("config.bettercommands.numeralStyle");
            context.waitTick();
            require(config.numeralStyle() == NumeralStyle.ROMAN, "Numeral selector did not return to Roman");
            context.takeScreenshot("bettercommands-display-roman");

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
