package com.ravistarr.bettercommands;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.give.ItemCommandWriter;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.Holder;

import java.util.List;

/** /give: bigger caps, shulker packing, old NBT, plain-word options, copy and suggestions. */
public final class GiveTests {
    @SuppressWarnings("removal")
    @GameTest
    public void bigGivePacksOverflowIntoShulkerBoxes(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = survivalPlayer(h);
            run(player, "give @s minecraft:stone 10000");
            List<ItemEntity> drops = drops(h, player);
            long boxes = drops.stream().filter(e -> e.getItem().is(Items.SHULKER_BOX)).count();
            check(boxes == drops.size() && boxes >= 1 && boxes <= 5,
                "overflow should drop as at most 5 shulker boxes, got " + drops.size() + " drops");
            check(stoneInInventory(player) + stoneInDrops(drops) == 10000, "every stone should arrive, got "
                + (stoneInInventory(player) + stoneInDrops(drops)));
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void packingCanBeTurnedOff(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            BetterCommandsConfig.give().packIntoShulkerBoxes = false;
            ServerPlayer player = survivalPlayer(h);
            run(player, "give @s minecraft:stone 6400");
            List<ItemEntity> drops = drops(h, player);
            check(drops.stream().noneMatch(e -> e.getItem().is(Items.SHULKER_BOX)), "no boxes when packing is off");
            check(stoneInInventory(player) + stoneInDrops(drops) == 6400, "every stone should arrive");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void limitsHoldAndNeverGoBelowVanilla(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            BetterCommandsConfig.give().enabled = false;
            check(fails(player, "give @s minecraft:stone 6401"), "vanilla's cap applies when the module is off");

            BetterCommandsConfig.give().enabled = true;
            BetterCommandsConfig.give().maxTotalCount = 10;
            run(player, "give @s minecraft:stone 6400");
            check(fails(player, "give @s minecraft:stone 6401"), "a low setting must not go below vanilla's cap");

            BetterCommandsConfig.give().maxTotalCount = 1_000_000;
            BetterCommandsConfig.give().maxDropsPerPlayer = 2;
            check(fails(player, "give @s minecraft:stone 100000"), "the drop limit should refuse huge gives");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void oldNbtSyntaxIsConverted(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            run(player, "give @s minecraft:diamond_sword{Enchantments:[{id:\"minecraft:sharpness\",lvl:5s}],"
                + "display:{Name:'{\"text\":\"Old\"}'},Unbreakable:1b}");
            ItemStack sword = first(player, Items.DIAMOND_SWORD);
            check(level(h, sword, Enchantments.SHARPNESS) == 5, "sharpness 5 should survive the conversion");
            check(sword.has(DataComponents.UNBREAKABLE), "Unbreakable should become the unbreakable component");
            check(sword.getHoverName().getString().equals("Old"), "display.Name should become the custom name");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void plainWordOptionsBuildTheItem(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            run(player, "give @s minecraft:diamond_sword with enchant sharpness 1000 name \"&6Excalibur\" "
                + "unbreakable lore \"Forged in lava\" attribute attack_damage 50 add_value mainhand");
            ItemStack sword = first(player, Items.DIAMOND_SWORD);
            check(level(h, sword, Enchantments.SHARPNESS) == 1000, "enchant level should go past 255");
            check(sword.getHoverName().getString().equals("Excalibur"), "name should drop the & codes");
            check(sword.has(DataComponents.UNBREAKABLE), "unbreakable");
            check(sword.get(DataComponents.LORE).lines().size() == 1, "one lore line");
            check(sword.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
                    .anyMatch(entry -> entry.modifier().id().getPath().equals("give_0") && entry.modifier().amount() == 50),
                "the attribute modifier should be added next to the sword's own");

            run(player, "give @s minecraft:leather_helmet 2 with color red");
            check(count(player, Items.LEATHER_HELMET) == 2, "count goes before 'with'");
            check(first(player, Items.LEATHER_HELMET).get(DataComponents.DYED_COLOR).rgb() == 0xB02E26, "red dye color");

            check(fails(player, "give @s minecraft:stick with sparkle"), "unknown options should be refused");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void copiedCommandGivesTheSameItem(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            run(player, "give @s minecraft:netherite_sword[enchantments={\"minecraft:looting\":7},"
                + "custom_name=\"Copy me\",!minecraft:tool]");
            ItemStack original = first(player, Items.NETHERITE_SWORD).copy();
            player.getInventory().clearContent();
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, original.copy());
            run(player, "bettercommands give copy");

            String command = ItemCommandWriter.giveCommand(original, h.getLevel().registryAccess());
            player.getInventory().clearContent();
            run(player, command);
            ItemStack copy = first(player, Items.NETHERITE_SWORD);
            check(ItemStack.isSameItemSameComponents(original, copy), "copy should match: " + command);
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void suggestionsCoverOptionsAndBracketValues(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            check(suggests(h, player, "give @s minecraft:diamond_sword with ", "enchant"), "keywords after 'with'");
            check(suggests(h, player, "give @s minecraft:diamond_sword with enchant sha", "minecraft:sharpness"),
                "enchantment IDs after 'enchant'");
            check(suggests(h, player, "give @s minecraft:diamond_sword with enchant sharpness 5 ", "name"),
                "keywords after a complete option");
            check(suggests(h, player, "give @s minecraft:diamond_sword[enchantments={", "\"minecraft:sharpness\""),
                "quoted enchantment IDs inside the enchantments component");
            check(suggests(h, player, "give @s minecraft:diamond_sword[attribute_modifiers=[{operation:", "add_value"),
                "operations inside attribute_modifiers");
        });
    }

    private interface Body {
        void run() throws Exception;
    }

    /** Runs {@code body} with default /give settings and restores the previous ones after. */
    private static void withDefaults(GameTestHelper h, Body body) throws Exception {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        BetterCommandsConfig.GiveSettings saved = config.give;
        config.give = new BetterCommandsConfig.GiveSettings();
        try {
            body.run();
        } finally {
            config.give = saved;
        }
        h.succeed();
    }

    /** Mock players start in creative, where the inventory voids what doesn't fit instead of dropping it. */
    @SuppressWarnings("removal")
    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // Mock players all start at the origin; give each test its own spot so drops don't mix.
        player.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 1, 0.5)));
        return player;
    }

    private static void run(ServerPlayer player, String command) throws CommandSyntaxException {
        CommandSourceStack source = player.createCommandSourceStack()
            .withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        TestCommands.execute(source, command);
    }

    private static boolean fails(ServerPlayer player, String command) {
        try {
            run(player, command);
            return false;
        } catch (CommandSyntaxException expected) {
            return true;
        }
    }

    private static boolean suggests(GameTestHelper h, ServerPlayer player, String command, String expected) {
        ServerPlayerSuggestionContext context = new ServerPlayerSuggestionContext(player) {
            @Override
            public PermissionSet permissions() {
                return PermissionSet.ALL_PERMISSIONS;
            }
        };
        List<String> texts = h.getLevel().getServer().getCommands().suggestionBox()
            .parse(command, context).computeSuggestions().join()
            .getList().stream().map(Suggestion::getText).toList();
        if (!texts.contains(expected)) {
            throw new AssertionError("'" + command + "' should suggest " + expected + ", got " + texts);
        }
        return true;
    }

    private static List<ItemEntity> drops(GameTestHelper h, ServerPlayer player) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2),
            // The fake pickup-animation item can never be picked up; real drops can at once.
            entity -> !entity.getItem().isEmpty() && !entity.hasPickUpDelay());
    }

    private static int stoneInInventory(ServerPlayer player) {
        return count(player, Items.STONE);
    }

    private static int stoneInDrops(List<ItemEntity> drops) {
        int total = 0;
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            if (stack.is(Items.STONE)) {
                total += stack.getCount();
            } else {
                total += stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .nonEmptyItemCopyStream().filter(s -> s.is(Items.STONE)).mapToInt(ItemStack::getCount).sum();
            }
        }
        return total;
    }

    private static int count(ServerPlayer player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static ItemStack first(ServerPlayer player, net.minecraft.world.item.Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                return stack;
            }
        }
        throw new AssertionError("player has no " + item);
    }

    private static int level(GameTestHelper h, ItemStack stack,
                             net.minecraft.resources.ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        return stack.getEnchantments().getLevel(holder);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
