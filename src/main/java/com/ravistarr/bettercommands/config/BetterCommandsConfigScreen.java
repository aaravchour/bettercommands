package com.ravistarr.bettercommands.config;

import com.ravistarr.bettereffectcommand.config.BetterEffectCommandConfig;
import com.ravistarr.bettereffectcommand.config.NumeralStyle;
import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Unified settings: one screen, one tab per module. Cloth Config if present, else vanilla tabs. */
public final class BetterCommandsConfigScreen {
    public static final String EFFECT_TAB_KEY = "config.bettercommands.tab.effects";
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
        ConfigBuilder builder = ConfigBuilder.create()
            .setParentScreen(parent)
            .setTitle(Component.translatable("config.bettercommands.title"))
            .setDoesConfirmSave(false);
        builder.setSavingRunnable(BetterCommandsConfigScreen::saveAll);
        ConfigEntryBuilder entry = builder.entryBuilder();

        ConfigCategory effects = builder.getOrCreateCategory(Component.translatable(EFFECT_TAB_KEY));
        BetterEffectCommandConfig effectConfig = BetterEffectCommandConfig.get();
        effects.addEntry(entry.startEnumSelector(
                Component.translatable("config.bettercommands.numeral_style"),
                NumeralStyle.class,
                effectConfig.numeralStyle())
            .setSaveConsumer(value -> effectConfig.numeralStyle = value)
            .build());

        ConfigCategory enchantments = builder.getOrCreateCategory(Component.translatable(ENCHANTMENT_TAB_KEY));
        BetterEnchantCommandConfig enchantConfig = BetterEnchantCommandConfig.get();
        enchantments.addEntry(entry.startBooleanToggle(
                Component.translatable("config.betterenchantcommand.removeAnvilCostLimit"),
                enchantConfig.removeAnvilCostLimit)
            .setSaveConsumer(value -> enchantConfig.removeAnvilCostLimit = value)
            .build());
        enchantments.addEntry(entry.startBooleanToggle(
                Component.translatable("config.betterenchantcommand.forceEnchantAnyItem"),
                enchantConfig.forceEnchantAnyItem)
            .setSaveConsumer(value -> enchantConfig.forceEnchantAnyItem = value)
            .build());
        enchantments.addEntry(entry.startBooleanToggle(
                Component.translatable("config.betterenchantcommand.useArabicNumerals"),
                enchantConfig.useArabicNumerals)
            .setSaveConsumer(value -> enchantConfig.useArabicNumerals = value)
            .build());
        enchantments.addEntry(entry.startIntField(
                Component.translatable("config.betterenchantcommand.maxEffectRadius"),
                enchantConfig.maxEffectRadius)
            .setMin(16).setMax(256)
            .setSaveConsumer(value -> enchantConfig.maxEffectRadius = value)
            .build());
        enchantments.addEntry(entry.startIntField(
                Component.translatable("config.betterenchantcommand.maxProjectiles"),
                enchantConfig.maxProjectiles)
            .setMin(3).setMax(4096)
            .setSaveConsumer(value -> enchantConfig.maxProjectiles = value)
            .build());
        enchantments.addEntry(entry.startIntField(
                Component.translatable("config.betterenchantcommand.maxEnchantedDrops"),
                enchantConfig.maxEnchantedDrops)
            .setMin(64).setMax(65536)
            .setSaveConsumer(value -> enchantConfig.maxEnchantedDrops = value)
            .build());
        enchantments.addEntry(entry.startDoubleField(
                Component.translatable("config.betterenchantcommand.maxMovementMultiplier"),
                enchantConfig.maxMovementMultiplier)
            .setMin(1).setMax(64)
            .setSaveConsumer(value -> enchantConfig.maxMovementMultiplier = value)
            .build());
        enchantments.addEntry(entry.startDoubleField(
                Component.translatable("config.betterenchantcommand.maxEnchantmentImpulse"),
                enchantConfig.maxEnchantmentImpulse)
            .setMin(4).setMax(256)
            .setSaveConsumer(value -> enchantConfig.maxEnchantmentImpulse = value)
            .build());

        return builder.build();
    }

    static void saveAll() {
        BetterEffectCommandConfig.get().save();
        BetterEnchantCommandConfig.get().save();
    }
}
