package com.ravistarr.bettercommands.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Fallback (no Cloth Config) screen for the Attributes tab. Per-attribute ranges are
 * edited with Cloth Config or {@code /bettercommands attribute ...}.
 */
public final class AttributeSettingsScreen extends Screen {
    private final Screen parent;
    private final BetterCommandsConfig.AttributeSettings config;

    public AttributeSettingsScreen(Screen parent) {
        super(Component.translatable(BetterCommandsConfigScreen.ATTRIBUTE_TAB_KEY));
        this.parent = parent;
        this.config = BetterCommandsConfig.attributes();
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        this.addRenderableWidget(CycleButton.onOffBuilder(config.enabled)
            .create(x, this.height / 4, 200, 20, Component.translatable("config.bettercommands.attribute.enabled"),
                (button, value) -> config.enabled = value));
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(x, this.height - 28, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 24, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("config.bettercommands.attribute.fallbackHint"),
            this.width / 2, this.height / 4 + 32, 0xFF808080);
    }

    @Override
    public void onClose() {
        ConfigApplier.saveAndApply();
        this.minecraft.gui.setScreen(parent);
    }
}
