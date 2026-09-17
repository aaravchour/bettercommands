package com.ravistarr.betterenchantcommand.util;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.Identifier;

/** IDs are registered by the shared enchantment attribute effect, including modded effects. */
public final class EnchantmentAttributeIds {
    private static final Set<Identifier> IDS = ConcurrentHashMap.newKeySet();
    private EnchantmentAttributeIds() {}
    public static void register(Identifier id) { IDS.add(id); }
    public static boolean contains(Identifier id) { return IDS.contains(id); }
}
