package com.ravistarr.betterenchantcommand.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class BetterEnchantCommandConfigScreen extends Screen {

    private final Screen parent;
    private final BetterEnchantCommandConfig config;

    public BetterEnchantCommandConfigScreen(Screen parent) {
        super(Component.literal("Better Enchant Command Settings"));
        this.parent = parent;
        this.config = BetterEnchantCommandConfig.get();
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = this.height / 4;

        this.addRenderableWidget(
            CycleButton.onOffBuilder(config.removeAnvilCostLimit)
                .create(
                    centerX - 100, y, 200, 20,
                    Component.literal("Remove Anvil Cost Limit"),
                    (button, value) -> config.removeAnvilCostLimit = value
                )
        );

        this.addRenderableWidget(
            CycleButton.onOffBuilder(config.forceEnchantAnyItem)
                .create(
                    centerX - 100, y + 24, 200, 20,
                    Component.literal("Force Enchant Any Item"),
                    (button, value) -> config.forceEnchantAnyItem = value
                )
        );

        this.addRenderableWidget(
            CycleButton.<Boolean>builder(
                    value -> Component.literal(value ? "Arabic (1, 2, 3)" : "Roman (I, II, III)"),
                    config.useArabicNumerals)
                .withValues(false, true)
                .create(
                    centerX - 100, y + 48, 200, 20,
                    Component.literal("Numeral Style"),
                    (button, value) -> config.useArabicNumerals = value
                )
        );

        this.addRenderableWidget(
            Button.builder(CommonComponents.GUI_DONE, button -> {
                config.save();
                this.minecraft.gui.setScreen(this.parent);
            }).bounds(centerX - 100, this.height - 28, 200, 20).build()
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, this.title, this.width / 2, this.height / 4 - 20, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        config.save();
        this.minecraft.gui.setScreen(this.parent);
    }
}
