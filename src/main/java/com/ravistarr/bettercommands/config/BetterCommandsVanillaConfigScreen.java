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
        // Two columns, so every tab fits above Done on small windows.
        tab(0, BetterCommandsConfigScreen.DISPLAY_TAB_KEY, () -> new DisplaySettingsScreen(this));
        tab(1, BetterCommandsConfigScreen.ENCHANTMENT_TAB_KEY, () -> new EnchantmentSettingsScreen(this));
        tab(2, BetterCommandsConfigScreen.ATTRIBUTE_TAB_KEY, () -> new AttributeSettingsScreen(this));
        tab(3, BetterCommandsConfigScreen.GIVE_TAB_KEY, () -> new GiveSettingsScreen(this));
        tab(4, BetterCommandsConfigScreen.EXECUTE_TAB_KEY, () -> new ExecuteSettingsScreen(this));
        tab(5, BetterCommandsConfigScreen.LOCATE_TAB_KEY, () -> new LocateSettingsScreen(this));
        tab(6, BetterCommandsConfigScreen.USABILITY_TAB_KEY, () -> new UsabilitySettingsScreen(this));
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(x, this.height - 28, 200, TAB_HEIGHT).build());
    }

    private void tab(int index, String key, java.util.function.Supplier<Screen> screen) {
        int x = this.width / 2 - 100 + (index % 2) * 102;
        int y = this.height / 4 + (index / 2) * (TAB_HEIGHT + TAB_SPACING);
        this.addRenderableWidget(Button.builder(tabLabel(key), button -> openTab(screen.get()))
            .bounds(x, y, 98, TAB_HEIGHT).build());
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
