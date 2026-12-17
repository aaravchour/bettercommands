package com.ravistarr.bettercommands.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Fallback (no Cloth Config) screen for the Enchantments tab. The numeric workload
 * budgets are only editable through Cloth Config or {@code /bettercommands enchant ...}.
 */
public final class EnchantmentSettingsScreen extends Screen {
    private final Screen parent;
    private final BetterCommandsConfig.Enchantments config;

    public EnchantmentSettingsScreen(Screen parent) {
        super(Component.translatable(BetterCommandsConfigScreen.ENCHANTMENT_TAB_KEY));
        this.parent = parent;
        this.config = BetterCommandsConfig.enchantments();
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        int y = this.height / 4;
        this.addRenderableWidget(CycleButton.onOffBuilder(config.removeAnvilCostLimit)
            .create(x, y, 200, 20, Component.translatable("config.bettercommands.enchant.removeAnvilCostLimit"),
                (button, value) -> config.removeAnvilCostLimit = value));
        this.addRenderableWidget(CycleButton.onOffBuilder(config.forceEnchantAnyItem)
            .create(x, y + 24, 200, 20, Component.translatable("config.bettercommands.enchant.forceEnchantAnyItem"),
                (button, value) -> config.forceEnchantAnyItem = value));
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(x, this.height - 28, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 24, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("config.bettercommands.enchant.budgetHint"),
            this.width / 2, this.height / 4 + 56, 0xFF808080);
    }

    @Override
    public void onClose() {
        BetterCommandsConfig.get().save();
        this.minecraft.gui.setScreen(parent);
    }
}
