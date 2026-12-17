package com.ravistarr.bettercommands.effect;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

import java.util.Map;

import static java.util.Map.entry;

public final class EffectPolicies {
    private static final Map<String, EffectPolicy> VANILLA = Map.ofEntries(
        entry("minecraft:speed", EffectPolicy.NUMERIC),
        entry("minecraft:slowness", EffectPolicy.NUMERIC),
        entry("minecraft:haste", EffectPolicy.NUMERIC),
        entry("minecraft:mining_fatigue", EffectPolicy.NUMERIC),
        entry("minecraft:strength", EffectPolicy.NUMERIC),
        entry("minecraft:instant_health", EffectPolicy.NUMERIC),
        entry("minecraft:instant_damage", EffectPolicy.NUMERIC),
        entry("minecraft:jump_boost", EffectPolicy.NUMERIC),
        entry("minecraft:nausea", EffectPolicy.BINARY),
        entry("minecraft:regeneration", EffectPolicy.ENDPOINT),
        entry("minecraft:resistance", EffectPolicy.ENDPOINT),
        entry("minecraft:fire_resistance", EffectPolicy.BINARY),
        entry("minecraft:water_breathing", EffectPolicy.BINARY),
        entry("minecraft:invisibility", EffectPolicy.BINARY),
        entry("minecraft:blindness", EffectPolicy.BINARY),
        entry("minecraft:night_vision", EffectPolicy.BINARY),
        entry("minecraft:hunger", EffectPolicy.NUMERIC),
        entry("minecraft:weakness", EffectPolicy.NUMERIC),
        entry("minecraft:poison", EffectPolicy.ENDPOINT),
        entry("minecraft:wither", EffectPolicy.ENDPOINT),
        entry("minecraft:health_boost", EffectPolicy.NUMERIC),
        entry("minecraft:absorption", EffectPolicy.NUMERIC),
        entry("minecraft:saturation", EffectPolicy.ENDPOINT),
        entry("minecraft:glowing", EffectPolicy.BINARY),
        entry("minecraft:levitation", EffectPolicy.NUMERIC),
        entry("minecraft:luck", EffectPolicy.NUMERIC),
        entry("minecraft:unluck", EffectPolicy.NUMERIC),
        entry("minecraft:slow_falling", EffectPolicy.BINARY),
        entry("minecraft:conduit_power", EffectPolicy.NUMERIC),
        entry("minecraft:dolphins_grace", EffectPolicy.BINARY),
        entry("minecraft:bad_omen", EffectPolicy.OMEN),
        entry("minecraft:hero_of_the_village", EffectPolicy.NUMERIC),
        entry("minecraft:darkness", EffectPolicy.BINARY),
        entry("minecraft:trial_omen", EffectPolicy.OMEN),
        entry("minecraft:raid_omen", EffectPolicy.OMEN),
        entry("minecraft:wind_charged", EffectPolicy.TRIGGERED),
        entry("minecraft:weaving", EffectPolicy.TRIGGERED),
        entry("minecraft:oozing", EffectPolicy.TRIGGERED),
        entry("minecraft:infested", EffectPolicy.TRIGGERED),
        entry("minecraft:breath_of_the_nautilus", EffectPolicy.BINARY),
        entry("minecraft:freezing", EffectPolicy.BINARY)
    );

    private EffectPolicies() {
    }

    public static EffectPolicy forEffect(MobEffect effect) {
        return VANILLA.getOrDefault(id(effect), EffectPolicy.NUMERIC);
    }

    public static boolean hasExplicitVanillaPolicy(MobEffect effect) {
        return VANILLA.containsKey(id(effect));
    }

    public static int explicitVanillaPolicyCount() {
        return VANILLA.size();
    }

    private static String id(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.getKey(effect).toString();
    }
}
