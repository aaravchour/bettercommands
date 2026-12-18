package com.ravistarr.bettercommands.give;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Writes an item stack as {@code /give} input that parses back to the same item. */
public final class ItemCommandWriter {
    /** Longest command a player can type in chat. Command blocks take far more. */
    public static final int CHAT_LIMIT = 256;

    private ItemCommandWriter() {
    }

    /** {@code minecraft:diamond_sword[enchantments={...},!damage]}: the item argument of /give. */
    public static String itemArgument(ItemStack stack, HolderLookup.Provider registries) {
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        List<String> parts = new ArrayList<>();
        DataComponentPatch.SplitResult patch = stack.getComponentsPatch().split();
        for (TypedDataComponent<?> component : patch.added()) {
            DataComponentType<?> type = component.type();
            if (type.isTransient() || type.codec() == null) {
                continue;
            }
            component.encodeValue(ops).result()
                .ifPresent(tag -> parts.add(id(type) + "=" + tag));
        }
        for (DataComponentType<?> type : patch.removed()) {
            parts.add("!" + id(type));
        }
        String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return parts.isEmpty() ? item : item + "[" + String.join(",", parts) + "]";
    }

    /** A full command: {@code give @s <item> <count>}, with the count left out when it's 1. */
    public static String giveCommand(ItemStack stack, HolderLookup.Provider registries) {
        String command = "give @s " + itemArgument(stack, registries);
        return stack.getCount() > 1 ? command + " " + stack.getCount() : command;
    }

    private static String id(DataComponentType<?> type) {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type).toString();
    }
}
