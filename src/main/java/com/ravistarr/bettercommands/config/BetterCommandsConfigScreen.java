package com.ravistarr.bettercommands.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Unified settings: one screen, one tab per section. Cloth Config if present, else vanilla buttons. */
public final class BetterCommandsConfigScreen {
    public static final String DISPLAY_TAB_KEY = "config.bettercommands.tab.display";
    public static final String ENCHANTMENT_TAB_KEY = "config.bettercommands.tab.enchantments";

    private BetterCommandsConfigScreen() {
    }

    public static Screen of(Screen parent) {
        if (ClothConfigPresent.available) {
            return clothScreen(parent);
        }
        return new BetterCommandsVanillaConfigScreen(parent);
    }

    private static Screen clothScreen(Screen parent) {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        BetterCommandsConfig.Enchantments enchant = config.enchantments;
        ConfigBuilder builder = ConfigBuilder.create()
            .setParentScreen(parent)
            .setTitle(Component.translatable("config.bettercommands.title"))
            .setDoesConfirmSave(false)
            .setSavingRunnable(config::save);
        ConfigEntryBuilder entry = builder.entryBuilder();

        ConfigCategory display = builder.getOrCreateCategory(Component.translatable(DISPLAY_TAB_KEY));
        display.addEntry(entry.startEnumSelector(label("numeralStyle"), NumeralStyle.class, config.numeralStyle())
            .setDefaultValue(NumeralStyle.ROMAN)
            .setEnumNameProvider(style -> DisplaySettingsScreen.styleLabel((NumeralStyle) style))
            .setSaveConsumer(value -> config.numeralStyle = value)
            .build());

        ConfigCategory enchantments = builder.getOrCreateCategory(Component.translatable(ENCHANTMENT_TAB_KEY));
        enchantments.addEntry(entry.startBooleanToggle(label("enchant.removeAnvilCostLimit"), enchant.removeAnvilCostLimit)
            .setDefaultValue(false)
            .setSaveConsumer(value -> enchant.removeAnvilCostLimit = value)
            .build());
        enchantments.addEntry(entry.startBooleanToggle(label("enchant.forceEnchantAnyItem"), enchant.forceEnchantAnyItem)
            .setDefaultValue(true)
            .setSaveConsumer(value -> enchant.forceEnchantAnyItem = value)
            .build());
        enchantments.addEntry(entry.startIntField(label("enchant.maxEffectRadius"), enchant.maxEffectRadius)
            .setMin(16).setMax(256).setDefaultValue(64)
            .setSaveConsumer(value -> enchant.maxEffectRadius = value)
            .build());
        enchantments.addEntry(entry.startIntField(label("enchant.maxProjectiles"), enchant.maxProjectiles)
            .setMin(3).setMax(4096).setDefaultValue(257)
            .setSaveConsumer(value -> enchant.maxProjectiles = value)
            .build());
        enchantments.addEntry(entry.startIntField(label("enchant.maxEnchantedDrops"), enchant.maxEnchantedDrops)
            .setMin(64).setMax(65536).setDefaultValue(4096)
            .setSaveConsumer(value -> enchant.maxEnchantedDrops = value)
            .build());
        enchantments.addEntry(entry.startDoubleField(label("enchant.maxMovementMultiplier"), enchant.maxMovementMultiplier)
            .setMin(1).setMax(64).setDefaultValue(16)
            .setSaveConsumer(value -> enchant.maxMovementMultiplier = value)
            .build());
        enchantments.addEntry(entry.startDoubleField(label("enchant.maxEnchantmentImpulse"), enchant.maxEnchantmentImpulse)
            .setMin(4).setMax(256).setDefaultValue(64)
            .setSaveConsumer(value -> enchant.maxEnchantmentImpulse = value)
            .build());

        return builder.build();
    }

    private static Component label(String key) {
        return Component.translatable("config.bettercommands." + key);
    }
}
