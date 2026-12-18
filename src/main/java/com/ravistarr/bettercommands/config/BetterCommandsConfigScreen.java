package com.ravistarr.bettercommands.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import com.ravistarr.bettercommands.attribute.AttributeLimits;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Unified settings: one screen, one tab per section. Cloth Config if present, else vanilla buttons. */
public final class BetterCommandsConfigScreen {
    public static final String DISPLAY_TAB_KEY = "config.bettercommands.tab.display";
    public static final String ENCHANTMENT_TAB_KEY = "config.bettercommands.tab.enchantments";
    public static final String ATTRIBUTE_TAB_KEY = "config.bettercommands.tab.attributes";
    public static final String GIVE_TAB_KEY = "config.bettercommands.tab.give";
    public static final String EXECUTE_TAB_KEY = "config.bettercommands.tab.execute";
    public static final String LOCATE_TAB_KEY = "config.bettercommands.tab.locate";
    public static final String USABILITY_TAB_KEY = "config.bettercommands.tab.usability";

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
            .setSavingRunnable(ConfigApplier::saveAndApply);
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

        BetterCommandsConfig.AttributeSettings attributeSettings = config.attributes;
        ConfigCategory attributes = builder.getOrCreateCategory(Component.translatable(ATTRIBUTE_TAB_KEY));
        attributes.addEntry(entry.startTextDescription(label("attribute.hint")).build());
        attributes.addEntry(entry.startBooleanToggle(label("attribute.enabled"), attributeSettings.enabled)
            .setDefaultValue(true)
            .setSaveConsumer(value -> attributeSettings.enabled = value)
            .build());
        AttributeLimits.PRESETS.forEach((id, preset) -> {
            BetterCommandsConfig.Limit limit = attributeSettings.limits
                .computeIfAbsent(id.toString(), key -> new BetterCommandsConfig.Limit());
            Component name = Component.translatable("attribute.name." + id.getPath());
            if (id.getPath().equals("scale")) {
                attributes.addEntry(entry.startDoubleField(Component.translatable("config.bettercommands.attribute.min", name),
                        limit.min != null ? limit.min : preset.defaults().min())
                    .setMin(preset.ceiling().min()).setMax(preset.ceiling().max())
                    .setDefaultValue(preset.defaults().min())
                    .setSaveConsumer(value -> limit.min = value)
                    .build());
            }
            attributes.addEntry(entry.startDoubleField(Component.translatable("config.bettercommands.attribute.max", name),
                    limit.max != null ? limit.max : preset.defaults().max())
                .setMin(preset.ceiling().min()).setMax(preset.ceiling().max())
                .setDefaultValue(preset.defaults().max())
                .setSaveConsumer(value -> limit.max = value)
                .build());
        });

        BetterCommandsConfig.GiveSettings giveSettings = config.give;
        ConfigCategory give = builder.getOrCreateCategory(Component.translatable(GIVE_TAB_KEY));
        give.addEntry(entry.startTextDescription(label("give.hint")).build());
        give.addEntry(entry.startBooleanToggle(label("give.enabled"), giveSettings.enabled)
            .setDefaultValue(true)
            .setSaveConsumer(value -> giveSettings.enabled = value)
            .build());
        give.addEntry(entry.startBooleanToggle(label("give.packIntoShulkerBoxes"), giveSettings.packIntoShulkerBoxes)
            .setDefaultValue(true)
            .setSaveConsumer(value -> giveSettings.packIntoShulkerBoxes = value)
            .build());
        give.addEntry(entry.startIntField(label("give.maxTotalCount"), giveSettings.maxTotalCount)
            .setMin(1).setMax(BetterCommandsConfig.GiveSettings.MAX_TOTAL_CEILING).setDefaultValue(100_000)
            .setSaveConsumer(value -> giveSettings.maxTotalCount = value)
            .build());
        give.addEntry(entry.startIntField(label("give.maxDropsPerPlayer"), giveSettings.maxDropsPerPlayer)
            .setMin(1).setMax(BetterCommandsConfig.GiveSettings.MAX_DROPS_CEILING).setDefaultValue(128)
            .setSaveConsumer(value -> giveSettings.maxDropsPerPlayer = value)
            .build());

        BetterCommandsConfig.ExecuteSettings executeSettings = config.execute;
        ConfigCategory execute = builder.getOrCreateCategory(Component.translatable(EXECUTE_TAB_KEY));
        execute.addEntry(entry.startTextDescription(label("execute.hint")).build());
        execute.addEntry(entry.startBooleanToggle(label("execute.enabled"), executeSettings.enabled)
            .setDefaultValue(true)
            .setSaveConsumer(value -> executeSettings.enabled = value)
            .build());
        execute.addEntry(entry.startIntField(label("execute.maxBlocksCompared"), executeSettings.maxBlocksCompared)
            .setTooltip(label("execute.maxBlocksCompared.tooltip"))
            .setMin(0).setMax(BetterCommandsConfig.ExecuteSettings.MAX_BLOCKS_CEILING).setDefaultValue(0)
            .setSaveConsumer(value -> executeSettings.maxBlocksCompared = value)
            .build());

        BetterCommandsConfig.LocateSettings locateSettings = config.locate;
        ConfigCategory locate = builder.getOrCreateCategory(Component.translatable(LOCATE_TAB_KEY));
        locate.addEntry(entry.startTextDescription(label("locate.hint")).build());
        locate.addEntry(entry.startBooleanToggle(label("locate.enabled"), locateSettings.enabled)
            .setDefaultValue(true)
            .setSaveConsumer(value -> locateSettings.enabled = value)
            .build());
        locate.addEntry(entry.startBooleanToggle(label("locate.biomeSearchInBackground"),
                locateSettings.biomeSearchInBackground)
            .setDefaultValue(true)
            .setSaveConsumer(value -> locateSettings.biomeSearchInBackground = value)
            .build());
        locate.addEntry(entry.startIntField(label("locate.structureRadius"), locateSettings.structureRadius)
            .setMin(BetterCommandsConfig.LocateSettings.VANILLA_STRUCTURE_RADIUS).setMax(BetterCommandsConfig.LocateSettings.STRUCTURE_CEILING)
            .setDefaultValue(BetterCommandsConfig.LocateSettings.VANILLA_STRUCTURE_RADIUS)
            .setSaveConsumer(value -> locateSettings.structureRadius = value)
            .build());
        locate.addEntry(entry.startIntField(label("locate.maxStructureRadius"), locateSettings.maxStructureRadius)
            .setMin(BetterCommandsConfig.LocateSettings.VANILLA_STRUCTURE_RADIUS).setMax(BetterCommandsConfig.LocateSettings.STRUCTURE_CEILING)
            .setDefaultValue(300)
            .setSaveConsumer(value -> locateSettings.maxStructureRadius = value)
            .build());
        locate.addEntry(entry.startIntField(label("locate.biomeRadius"), locateSettings.biomeRadius)
            .setMin(BetterCommandsConfig.LocateSettings.VANILLA_BIOME_RADIUS).setMax(BetterCommandsConfig.LocateSettings.BIOME_CEILING)
            .setDefaultValue(BetterCommandsConfig.LocateSettings.VANILLA_BIOME_RADIUS)
            .setSaveConsumer(value -> locateSettings.biomeRadius = value)
            .build());
        locate.addEntry(entry.startIntField(label("locate.maxBiomeRadius"), locateSettings.maxBiomeRadius)
            .setMin(BetterCommandsConfig.LocateSettings.VANILLA_BIOME_RADIUS).setMax(BetterCommandsConfig.LocateSettings.BIOME_CEILING)
            .setDefaultValue(25_600)
            .setSaveConsumer(value -> locateSettings.maxBiomeRadius = value)
            .build());
        locate.addEntry(entry.startIntField(label("locate.poiRadius"), locateSettings.poiRadius)
            .setMin(BetterCommandsConfig.LocateSettings.VANILLA_POI_RADIUS).setMax(BetterCommandsConfig.LocateSettings.POI_CEILING)
            .setDefaultValue(BetterCommandsConfig.LocateSettings.VANILLA_POI_RADIUS)
            .setSaveConsumer(value -> locateSettings.poiRadius = value)
            .build());
        locate.addEntry(entry.startIntField(label("locate.maxPoiRadius"), locateSettings.maxPoiRadius)
            .setMin(BetterCommandsConfig.LocateSettings.VANILLA_POI_RADIUS).setMax(BetterCommandsConfig.LocateSettings.POI_CEILING)
            .setDefaultValue(1024)
            .setSaveConsumer(value -> locateSettings.maxPoiRadius = value)
            .build());

        BetterCommandsConfig.UsabilitySettings usability = config.usability;
        BetterCommandsConfig.UsabilitySettings defaults = new BetterCommandsConfig.UsabilitySettings();
        ConfigCategory easier = builder.getOrCreateCategory(Component.translatable(USABILITY_TAB_KEY));
        easier.addEntry(entry.startTextDescription(label("usability.hint")).build());
        easier.addEntry(entry.startBooleanToggle(label("usability.didYouMean"), usability.didYouMean)
            .setDefaultValue(defaults.didYouMean).setSaveConsumer(value -> usability.didYouMean = value).build());
        easier.addEntry(entry.startBooleanToggle(label("usability.oldGameRuleNames"), usability.oldGameRuleNames)
            .setDefaultValue(defaults.oldGameRuleNames).setSaveConsumer(value -> usability.oldGameRuleNames = value).build());
        easier.addEntry(entry.startBooleanToggle(label("usability.timeUnits"), usability.timeUnits)
            .setDefaultValue(defaults.timeUnits).setSaveConsumer(value -> usability.timeUnits = value).build());
        easier.addEntry(entry.startBooleanToggle(label("usability.clickableResults"), usability.clickableResults)
            .setDefaultValue(defaults.clickableResults).setSaveConsumer(value -> usability.clickableResults = value).build());
        easier.addEntry(entry.startBooleanToggle(label("usability.helpExamples"), usability.helpExamples)
            .setDefaultValue(defaults.helpExamples).setSaveConsumer(value -> usability.helpExamples = value).build());
        easier.addEntry(entry.startIntField(label("usability.undoSteps"), usability.undoSteps)
            .setMin(0).setMax(BetterCommandsConfig.UsabilitySettings.MAX_UNDO_STEPS_CEILING)
            .setDefaultValue(defaults.undoSteps).setSaveConsumer(value -> usability.undoSteps = value).build());
        easier.addEntry(entry.startIntField(label("usability.undoMaxBlocks"), usability.undoMaxBlocks)
            .setMin(1).setMax(BetterCommandsConfig.UsabilitySettings.MAX_UNDO_BLOCKS_CEILING)
            .setDefaultValue(defaults.undoMaxBlocks).setSaveConsumer(value -> usability.undoMaxBlocks = value).build());
        easier.addEntry(entry.startBooleanToggle(label("usability.confirmRiskyCommands"), usability.confirmRiskyCommands)
            .setDefaultValue(defaults.confirmRiskyCommands)
            .setSaveConsumer(value -> usability.confirmRiskyCommands = value).build());
        easier.addEntry(entry.startIntField(label("usability.confirmKillAbove"), usability.confirmKillAbove)
            .setMin(1).setDefaultValue(defaults.confirmKillAbove)
            .setSaveConsumer(value -> usability.confirmKillAbove = value).build());
        easier.addEntry(entry.startIntField(label("usability.confirmFillAbove"), usability.confirmFillAbove)
            .setMin(1).setDefaultValue(defaults.confirmFillAbove)
            .setSaveConsumer(value -> usability.confirmFillAbove = value).build());

        return builder.build();
    }

    private static Component label(String key) {
        return Component.translatable("config.bettercommands." + key);
    }
}
