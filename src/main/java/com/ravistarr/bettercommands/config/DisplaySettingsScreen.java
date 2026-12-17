package com.ravistarr.bettercommands.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Fallback (no Cloth Config) screen for the Display tab: how levels are written. */
public final class DisplaySettingsScreen extends Screen {
    private final Screen parent;
    private final BetterCommandsConfig config;

    public DisplaySettingsScreen(Screen parent) {
        super(Component.translatable(BetterCommandsConfigScreen.DISPLAY_TAB_KEY));
        this.parent = parent;
        this.config = BetterCommandsConfig.get();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        this.addRenderableWidget(
            CycleButton.<NumeralStyle>builder(DisplaySettingsScreen::styleLabel, config.numeralStyle())
                .withValues(NumeralStyle.ROMAN, NumeralStyle.ARABIC)
                .create(centerX - 100, this.height / 4, 200, 20,
                    Component.translatable("config.bettercommands.numeralStyle"),
                    (button, value) -> config.numeralStyle = value)
        );
        this.addRenderableWidget(
            Button.builder(CommonComponents.GUI_DONE, button -> onClose())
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
        ConfigApplier.saveAndApply();
        this.minecraft.gui.setScreen(parent);
    }

    static Component styleLabel(NumeralStyle style) {
        return Component.translatable("config.bettercommands.numeralStyle." + style.name().toLowerCase(java.util.Locale.ROOT));
    }
}
