package com.ravistarr.bettercommands.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * Fallback (no Cloth Config) screen for the Easier Commands tab. The numeric limits are only
 * editable through Cloth Config or {@code /bettercommands usability ...}.
 */
public final class UsabilitySettingsScreen extends Screen {
    private final Screen parent;
    private final BetterCommandsConfig.UsabilitySettings config;
    private int row;

    public UsabilitySettingsScreen(Screen parent) {
        super(Component.translatable(BetterCommandsConfigScreen.USABILITY_TAB_KEY));
        this.parent = parent;
        this.config = BetterCommandsConfig.usability();
    }

    @Override
    protected void init() {
        row = 0;
        toggle("didYouMean", config.didYouMean, value -> config.didYouMean = value);
        toggle("oldGameRuleNames", config.oldGameRuleNames, value -> config.oldGameRuleNames = value);
        toggle("timeUnits", config.timeUnits, value -> config.timeUnits = value);
        toggle("clickableResults", config.clickableResults, value -> config.clickableResults = value);
        toggle("helpExamples", config.helpExamples, value -> config.helpExamples = value);
        toggle("confirmRiskyCommands", config.confirmRiskyCommands, value -> config.confirmRiskyCommands = value);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
    }

    private void toggle(String key, boolean value, Consumer<Boolean> setter) {
        int x = this.width / 2 - 155 + (row % 2) * 158;
        int y = this.height / 4 + (row / 2) * 24;
        row++;
        this.addRenderableWidget(CycleButton.onOffBuilder(value)
            .create(x, y, 152, 20, Component.translatable("config.bettercommands.usability." + key),
                (button, newValue) -> setter.accept(newValue)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 24, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("config.bettercommands.usability.fallbackHint"),
            this.width / 2, this.height / 4 + 80, 0xFF808080);
    }

    @Override
    public void onClose() {
        ConfigApplier.saveAndApply();
        this.minecraft.gui.setScreen(parent);
    }
}
