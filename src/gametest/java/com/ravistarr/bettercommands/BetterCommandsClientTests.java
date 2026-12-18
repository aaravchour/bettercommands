package com.ravistarr.bettercommands;

import com.ravistarr.bettercommands.config.AttributeSettingsScreen;
import com.ravistarr.bettercommands.config.BetterCommandsConfigScreen;
import com.ravistarr.bettercommands.config.BetterCommandsVanillaConfigScreen;
import com.ravistarr.bettercommands.config.ExecuteSettingsScreen;
import com.ravistarr.bettercommands.config.GiveSettingsScreen;
import com.ravistarr.bettercommands.config.LocateSettingsScreen;
import com.ravistarr.bettercommands.config.UsabilitySettingsScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.Screen;

public final class BetterCommandsClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            // Dev runtime includes Cloth Config, so the unified screen opens the tabbed Cloth UI.
            // Building it constructs every tab, Attributes included, so a broken entry fails here.
            context.setScreen(() -> BetterCommandsConfigScreen.of(null));
            context.waitForScreen(Screen.class);
            context.takeScreenshot("bettercommands-settings-cloth");
            context.setScreen(() -> new AttributeSettingsScreen(null));
            context.waitForScreen(AttributeSettingsScreen.class);
            context.takeScreenshot("bettercommands-attributes-fallback");
            context.setScreen(() -> new GiveSettingsScreen(null));
            context.waitForScreen(GiveSettingsScreen.class);
            context.takeScreenshot("bettercommands-give-fallback");
            context.setScreen(() -> new ExecuteSettingsScreen(null));
            context.waitForScreen(ExecuteSettingsScreen.class);
            context.takeScreenshot("bettercommands-execute-fallback");
            context.setScreen(() -> new LocateSettingsScreen(null));
            context.waitForScreen(LocateSettingsScreen.class);
            context.takeScreenshot("bettercommands-locate-fallback");
            context.setScreen(() -> new UsabilitySettingsScreen(null));
            context.waitForScreen(UsabilitySettingsScreen.class);
            context.takeScreenshot("bettercommands-usability-fallback");
            context.setScreen(() -> new BetterCommandsVanillaConfigScreen(null));
            context.waitForScreen(BetterCommandsVanillaConfigScreen.class);
            context.takeScreenshot("bettercommands-settings-fallback");
            context.setScreen(() -> null);
            context.waitForScreen(null);
        }
    }
}
