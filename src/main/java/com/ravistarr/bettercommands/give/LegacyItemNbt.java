package com.ravistarr.bettercommands.give;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Converts pre-1.20.5 item NBT, such as {@code diamond_sword{Enchantments:[{id:sharpness,lvl:5}]}},
 * into item components. It runs the game's own data upgrader, the same one that converts items
 * when an old world is loaded.
 */
public final class LegacyItemNbt {
    /** Data version of Minecraft 1.20.4, the last release that used item NBT. */
    public static final int LEGACY_DATA_VERSION = 3700;

    private LegacyItemNbt() {
    }

    public static DataResult<DataComponentPatch> toComponents(Holder<Item> item, CompoundTag tag, RegistryOps<Tag> ops) {
        CompoundTag stack = new CompoundTag();
        stack.putString("id", item.getRegisteredName());
        stack.putByte("Count", (byte) 1);
        stack.put("tag", tag);
        Dynamic<Tag> upgraded = DataFixers.getDataFixer().update(
            References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, stack),
            LEGACY_DATA_VERSION, SharedConstants.getCurrentVersion().dataVersion().version());
        return ItemStack.CODEC.parse(ops, upgraded.getValue()).map(ItemStack::getComponentsPatch);
    }
}
