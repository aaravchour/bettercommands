package com.ravistarr.bettereffectcommand.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class BetterEffectCommandConfigScreen extends Screen {
    private final Screen parent;
    private final BetterEffectCommandConfig config;

    public BetterEffectCommandConfigScreen(Screen parent) {
        super(Component.translatable("config.bettereffectcommand.title"));
        this.parent = parent;
        this.config = BetterEffectCommandConfig.get();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = this.height / 4;

        this.addRenderableWidget(
            CycleButton.<NumeralStyle>builder(this::styleLabel, config.numeralStyle())
                .withValues(NumeralStyle.ROMAN, NumeralStyle.ARABIC)
                .create(
                    centerX - 100,
                    y,
                    200,
                    20,
                    Component.translatable("config.bettereffectcommand.numeral_style"),
                    (button, value) -> config.numeralStyle = value
                )
        );

        this.addRenderableWidget(
            Button.builder(CommonComponents.GUI_DONE, button -> closeAndSave())
                .bounds(centerX - 100, this.height - 28, 200, 20)
                .build()
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 24, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        closeAndSave();
    }

    private Component styleLabel(NumeralStyle style) {
        return Component.translatable(
            style == NumeralStyle.ARABIC
                ? "config.bettereffectcommand.numeral_style.arabic"
                : "config.bettereffectcommand.numeral_style.roman"
        );
    }

    private void closeAndSave() {
        config.save();
        this.minecraft.gui.setScreen(parent);
    }
}

