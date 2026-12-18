package com.ravistarr.bettercommands.give;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Gives items like vanilla {@code /give}, but with a configurable total cap, and packs whatever
 * doesn't fit in the inventory into shulker boxes so a big give drops a few boxes instead of
 * hundreds of item entities.
 */
public final class GiveService {
    /** Vanilla's {@code GiveCommand.MAX_ALLOWED_ITEMSTACKS}. */
    public static final int VANILLA_MAX_STACKS = 100;
    public static final int SHULKER_SLOTS = 27;

    private static final Dynamic2CommandExceptionType TOO_MANY_ITEMS = new Dynamic2CommandExceptionType(
        (max, item) -> Component.translatableEscape("commands.give.failed.toomanyitems", max, item));
    private static final Dynamic2CommandExceptionType TOO_MANY_DROPS = new Dynamic2CommandExceptionType(
        (drops, limit) -> Component.literal("That /give could drop up to " + drops
            + " items per player, more than the limit of " + limit
            + ". Give fewer, or raise it with /bettercommands give maxDropsPerPlayer."));

    private GiveService() {
    }

    /** The most items one /give may hand each player for this item: never below vanilla's cap. */
    public static int maxCount(ItemStack prototype) {
        int vanilla = prototype.getMaxStackSize() * VANILLA_MAX_STACKS;
        BetterCommandsConfig.GiveSettings settings = BetterCommandsConfig.give();
        return settings.enabled ? Math.max(vanilla, settings.totalLimit()) : vanilla;
    }

    /** Worst-case item entities one player could receive as drops, assuming a full inventory. */
    public static long worstCaseDrops(ItemStack prototype, int count) {
        long stacks = Math.ceilDiv((long) count, prototype.getMaxStackSize());
        return packs(prototype) ? Math.ceilDiv(stacks, SHULKER_SLOTS) : stacks;
    }

    static boolean packs(ItemStack prototype) {
        BetterCommandsConfig.GiveSettings settings = BetterCommandsConfig.give();
        return settings.enabled && settings.packIntoShulkerBoxes && prototype.getItem().canFitInsideContainerItems();
    }

    /**
     * Gives {@code count} of {@code prototype} to each player and reports it like vanilla.
     *
     * @return the number of players given to
     */
    public static int give(CommandSourceStack source, ItemStack prototype, Collection<ServerPlayer> players, int count)
        throws CommandSyntaxException {
        int max = maxCount(prototype);
        if (count > max) {
            throw TOO_MANY_ITEMS.create(max, prototype.getDisplayName());
        }
        int vanillaMax = prototype.getMaxStackSize() * VANILLA_MAX_STACKS;
        long drops = worstCaseDrops(prototype, count);
        int dropLimit = BetterCommandsConfig.give().dropLimit();
        // Anything vanilla allows stays allowed, whatever the drop limit says.
        if (count > vanillaMax && drops > dropLimit) {
            throw TOO_MANY_DROPS.create(drops, dropLimit);
        }

        for (ServerPlayer player : players) {
            giveTo(player, prototype, count);
        }

        if (players.size() == 1) {
            ServerPlayer player = players.iterator().next();
            source.sendSuccess(() -> Component.translatable("commands.give.success.single",
                count, prototype.getDisplayName(), player.getDisplayName()), true);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.give.success.multiple",
                count, prototype.getDisplayName(), players.size()), true);
        }
        return players.size();
    }

    private static void giveTo(ServerPlayer player, ItemStack prototype, int count) {
        int maxStackSize = prototype.getMaxStackSize();
        // In creative the inventory takes everything and voids what doesn't fit, as in vanilla.
        List<ItemStack> overflow = new ArrayList<>();
        boolean addedAny = false;
        int remaining = count;
        while (remaining > 0) {
            int size = Math.min(maxStackSize, remaining);
            remaining -= size;
            ItemStack stack = prototype.copyWithCount(size);
            // Once the inventory turns a stack away, the rest goes straight to overflow.
            if (overflow.isEmpty()) {
                int before = stack.getCount();
                player.getInventory().add(stack);
                addedAny |= stack.getCount() < before;
            }
            if (!stack.isEmpty()) {
                overflow.add(stack);
            }
        }

        if (addedAny) {
            ItemEntity effect = player.createItemStackToDrop(prototype.copy(), false, false);
            if (effect != null) {
                effect.makeFakeItem();
                effect.level().addFreshEntity(effect);
            }
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
            player.containerMenu.broadcastChanges();
        }

        List<ItemStack> drops = overflow.size() > 1 && packs(prototype) ? pack(overflow) : overflow;
        for (ItemStack drop : drops) {
            ItemEntity entity = player.createItemStackToDrop(drop, false, false);
            if (entity != null) {
                entity.setNoPickUpDelay();
                entity.setTarget(player.getUUID());
                entity.level().addFreshEntity(entity);
            }
        }
    }

    /** Packs stacks into as few shulker boxes as possible, 27 stacks to a box. */
    public static List<ItemStack> pack(List<ItemStack> stacks) {
        List<ItemStack> boxes = new ArrayList<>();
        for (int start = 0; start < stacks.size(); start += SHULKER_SLOTS) {
            List<ItemStack> contents = stacks.subList(start, Math.min(start + SHULKER_SLOTS, stacks.size()));
            ItemStack box = new ItemStack(Items.SHULKER_BOX);
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.copyOf(contents)));
            boxes.add(box);
        }
        return boxes;
    }
}
