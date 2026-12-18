package com.ravistarr.bettercommands.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Vanilla fallback for the unified settings screen when Cloth Config is absent. */
public final class BetterCommandsVanillaConfigScreen extends Screen {
    private static final int TAB_HEIGHT = 20;
    private static final int TAB_SPACING = 4;

    private final Screen parent;
    private Screen activeTab;

    public BetterCommandsVanillaConfigScreen(Screen parent) {
        super(Component.translatable("config.bettercommands.title"));
        this.parent = parent;
        this.activeTab = this;
    }

    private Component tabLabel(String key) {
        return Component.translatable(key);
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        int y = this.height / 4;
        this.addRenderableWidget(Button.builder(tabLabel(BetterCommandsConfigScreen.DISPLAY_TAB_KEY), button ->
            openTab(new DisplaySettingsScreen(this)))
            .bounds(x, y, 200, TAB_HEIGHT).build());
        this.addRenderableWidget(Button.builder(tabLabel(BetterCommandsConfigScreen.ENCHANTMENT_TAB_KEY), button ->
            openTab(new EnchantmentSettingsScreen(this)))
            .bounds(x, y + TAB_HEIGHT + TAB_SPACING, 200, TAB_HEIGHT).build());
        this.addRenderableWidget(Button.builder(tabLabel(BetterCommandsConfigScreen.ATTRIBUTE_TAB_KEY), button ->
            openTab(new AttributeSettingsScreen(this)))
            .bounds(x, y + 2 * (TAB_HEIGHT + TAB_SPACING), 200, TAB_HEIGHT).build());
        this.addRenderableWidget(Button.builder(tabLabel(BetterCommandsConfigScreen.GIVE_TAB_KEY), button ->
            openTab(new GiveSettingsScreen(this)))
            .bounds(x, y + 3 * (TAB_HEIGHT + TAB_SPACING), 200, TAB_HEIGHT).build());
        this.addRenderableWidget(Button.builder(tabLabel(BetterCommandsConfigScreen.EXECUTE_TAB_KEY), button ->
            openTab(new ExecuteSettingsScreen(this)))
            .bounds(x, y + 4 * (TAB_HEIGHT + TAB_SPACING), 200, TAB_HEIGHT).build());
        this.addRenderableWidget(Button.builder(tabLabel(BetterCommandsConfigScreen.LOCATE_TAB_KEY), button ->
            openTab(new LocateSettingsScreen(this)))
            .bounds(x, y + 5 * (TAB_HEIGHT + TAB_SPACING), 200, TAB_HEIGHT).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(x, this.height - 28, 200, TAB_HEIGHT).build());
    }

    private void openTab(Screen tab) {
        this.activeTab = tab;
        this.minecraft.gui.setScreen(tab);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 30, 0xFFFFFFFF);
        graphics.centeredText(this.font,
            Component.translatable("config.bettercommands.fallback_hint"),
            this.width / 2, this.height / 4 - 16, 0xFF808080);
    }

    @Override
    public void onClose() {
        if (this.activeTab != this) {
            ConfigApplier.saveAndApply();
        }
        this.minecraft.gui.setScreen(parent);
    }
}
