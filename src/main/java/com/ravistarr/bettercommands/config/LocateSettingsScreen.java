package com.ravistarr.bettercommands.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Fallback (no Cloth Config) screen for the Locate tab. The search ranges are only
 * editable through Cloth Config or {@code /bettercommands locate ...}.
 */
public final class LocateSettingsScreen extends Screen {
    private final Screen parent;
    private final BetterCommandsConfig.LocateSettings config;

    public LocateSettingsScreen(Screen parent) {
        super(Component.translatable(BetterCommandsConfigScreen.LOCATE_TAB_KEY));
        this.parent = parent;
        this.config = BetterCommandsConfig.locate();
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        int y = this.height / 4;
        this.addRenderableWidget(CycleButton.onOffBuilder(config.enabled)
            .create(x, y, 200, 20, Component.translatable("config.bettercommands.locate.enabled"),
                (button, value) -> config.enabled = value));
        this.addRenderableWidget(CycleButton.onOffBuilder(config.biomeSearchInBackground)
            .create(x, y + 24, 200, 20, Component.translatable("config.bettercommands.locate.biomeSearchInBackground"),
                (button, value) -> config.biomeSearchInBackground = value));
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(x, this.height - 28, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 24, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("config.bettercommands.locate.fallbackHint"),
            this.width / 2, this.height / 4 + 56, 0xFF808080);
    }

    @Override
    public void onClose() {
        ConfigApplier.saveAndApply();
        this.minecraft.gui.setScreen(parent);
    }
}
