package com.ravistarr.bettercommands;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.UsabilitySettings;
import com.ravistarr.bettercommands.usability.DidYouMean;
import com.ravistarr.bettercommands.usability.Durations;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Did-you-mean hints, old game rule names and time units. */
public final class UsabilityTests {
    @GameTest
    public void closestNameIsFound(GameTestHelper h) {
        check(DidYouMean.closest("diamon_sword", BuiltInRegistries.ITEM.keySet().stream().map(Object::toString))
            .orElse("").equals("minecraft:diamond_sword"), "a missing letter");
        check(DidYouMean.closest("minecraft:zombei", Stream.of("minecraft:zombie", "minecraft:zoglin"))
            .orElse("").equals("minecraft:zombie"), "swapped letters");
        check(DidYouMean.closest("keepInventory", Stream.of("keep_inventory", "fall_damage"))
            .orElse("").equals("keep_inventory"), "old camelCase rule names");
        check(DidYouMean.closest("qqqqqqq", Stream.of("minecraft:stone")).isEmpty(), "nothing close, no guess");
        check(DidYouMean.closest("stone", Stream.of("stone")).isEmpty(), "no hint for a correct name");
        h.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest
    public void typosGetAClickableFix(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            List<Component> messages = new ArrayList<>();
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(PermissionSet.ALL_PERMISSIONS)
                .withSource(recorder(messages));
            run(h, source, "give @s minecraft:diamon_sword");
            check(saysFix(messages, "/give @s minecraft:diamond_sword"), "parse errors suggest the fix, got " + messages);

            messages.clear();
            run(h, source, "gamrule keep_inventory");
            check(saysFix(messages, "/gamerule keep_inventory"), "mistyped command names too, got " + messages);

            messages.clear();
            BetterCommandsConfig.usability().didYouMean = false;
            run(h, source, "give @s minecraft:diamon_sword");
            check(messages.stream().noneMatch(m -> m.getString().startsWith("Did you mean")), "can be turned off");
        });
    }

    @GameTest
    public void oldGameRuleNamesStillWork(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            GameRules rules = h.getLevel().getGameRules();
            boolean keep = rules.get(GameRules.KEEP_INVENTORY);
            boolean raids = rules.get(GameRules.RAIDS);
            try {
                TestCommands.execute(source, "gamerule keepInventory " + !keep);
                check(rules.get(GameRules.KEEP_INVENTORY) == !keep, "keepInventory sets keep_inventory");
                TestCommands.execute(source, "gamerule disableRaids true");
                check(!rules.get(GameRules.RAIDS), "disableRaids true turns raids off");
                check(TestCommands.execute(source, "gamerule doDaylightCycle")
                    == (rules.get(GameRules.ADVANCE_TIME) ? 1 : 0), "queries report the renamed rule");

                BetterCommandsConfig.usability().oldGameRuleNames = false;
                check(fails(source, "gamerule keepInventory true"), "can be turned off");
            } finally {
                rules.set(GameRules.KEEP_INVENTORY, keep, h.getLevel().getServer());
                rules.set(GameRules.RAIDS, raids, h.getLevel().getServer());
            }
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void durationsTakeUnits(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            check(Durations.ticks("5m") == 6000, "minutes");
            check(Durations.ticks("1h30m") == 108_000, "mixed units");
            check(Durations.ticks("1.5s") == 30, "fractions");
            check(Durations.ticks("abc") == null && Durations.ticks("30") == null, "not a duration");

            ServerPlayer player = h.makeMockServerPlayerInLevel();
            CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
            TestCommands.execute(source, "effect give @s minecraft:speed 2m");
            int duration = player.getEffect(MobEffects.SPEED).getDuration();
            check(duration > 2300 && duration <= 2400, "2m is 2400 ticks, got " + duration);
            TestCommands.execute(source, "effect give @s minecraft:haste 30 1");
            check(player.getEffect(MobEffects.HASTE).getDuration() <= 600, "plain numbers are still seconds");
            TestCommands.execute(source, "effect give @s minecraft:jump_boost 1m30s 2 true");
            check(player.getEffect(MobEffects.JUMP_BOOST).getAmplifier() == 2, "amplifier after a duration");

            TestCommands.execute(source(h), "weather clear 10m");
            check(fails(source(h), "weather clear 0m"), "durations keep their minimum");
        });
    }

    @GameTest
    public void summonTakesPlainWordOptions(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            net.minecraft.world.phys.Vec3 at = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5));
            String pos = String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", at.x, at.y, at.z);
            int made = TestCommands.execute(source, "summon minecraft:zombie " + pos
                + " with name \"&cBob\" baby noai armor diamond hand iron_sword health 50 tag bc_summon count 3");
            check(made == 3, "count summons several, got " + made);
            var zombies = h.getLevel().getEntities(
                net.minecraft.world.entity.EntityTypes.ZOMBIE, e -> e.entityTags().contains("bc_summon"));
            check(zombies.size() == 3, "three tagged zombies, got " + zombies.size());
            var zombie = zombies.get(0);
            check(zombie.isBaby() && zombie.isNoAi(), "baby and noai");
            check(zombie.getCustomName() != null && zombie.getCustomName().getString().equals("Bob"), "the name");
            check(zombie.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                .is(net.minecraft.world.item.Items.DIAMOND_HELMET), "diamond armor");
            check(zombie.getMaxHealth() == 50 && zombie.getHealth() == 50, "health 50");

            int stands = h.getLevel().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND, e -> true).size();
            check(fails(source, "summon minecraft:armor_stand " + pos + " with noai"), "noai needs a mob");
            check(h.getLevel().getEntities(net.minecraft.world.entity.EntityTypes.ARMOR_STAND, e -> true).size() == stands,
                "a failed option leaves nothing behind");
            check(fails(source, "summon minecraft:zombie " + pos + " with sparkly"), "unknown options are refused");
        });
    }

    @GameTest
    public void copiedEntitiesAndBlocksComeBack(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            var level = h.getLevel();
            var sheep = h.spawn(net.minecraft.world.entity.EntityTypes.SHEEP, new net.minecraft.core.BlockPos(1, 1, 1));
            sheep.setCustomName(Component.literal("Dolly"));
            sheep.addTag("bc_copy_original");
            String summon = com.ravistarr.bettercommands.usability.CopyLookedAt.summonCommand(sheep, level.registryAccess());
            check(!summon.contains("UUID"), "the copy gets a new UUID");
            TestCommands.execute(source, summon.replace("bc_copy_original", "bc_copy_copy"));
            var copies = level.getEntities(net.minecraft.world.entity.EntityTypes.SHEEP,
                e -> e.entityTags().contains("bc_copy_copy"));
            check(copies.size() == 1 && copies.get(0).getCustomName().getString().equals("Dolly"),
                "the summoned copy keeps its name");

            net.minecraft.core.BlockPos chest = new net.minecraft.core.BlockPos(2, 1, 2);
            h.setBlock(chest, net.minecraft.world.level.block.Blocks.CHEST);
            var container = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(h.absolutePos(chest));
            container.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            String setblock = com.ravistarr.bettercommands.usability.CopyLookedAt.setblockCommand(player,
                h.absolutePos(chest), level.registryAccess());
            h.setBlock(chest, net.minecraft.world.level.block.Blocks.AIR);
            TestCommands.execute(source, setblock);
            var restored = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(h.absolutePos(chest));
            check(restored != null && restored.getItem(0).getCount() == 7, "the chest comes back with its items");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void resultsAndHelpAreClickable(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            List<Component> messages = new ArrayList<>();
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(PermissionSet.ALL_PERMISSIONS).withSource(recorder(messages));
            run(h, source, "data get entity @s Health");
            check(messages.stream().anyMatch(m -> m.getStyle().getClickEvent()
                instanceof net.minecraft.network.chat.ClickEvent.CopyToClipboard), "data get copies on click, got " + messages);

            messages.clear();
            run(h, source, "help give");
            check(messages.stream().anyMatch(m -> suggests(m, "/give @a cooked_beef 64")), "help shows examples");

            messages.clear();
            run(h, source, "summon minecraft:zombei");
            check(messages.stream().anyMatch(m -> m.getString().startsWith("Did you mean minecraft:zombie")),
                "unknown entity IDs get a hint too, got " + messages);
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void undoPutsBlocksBack(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            List<Component> messages = new ArrayList<>();
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(PermissionSet.ALL_PERMISSIONS).withSource(recorder(messages));
            net.minecraft.core.BlockPos a = h.absolutePos(new net.minecraft.core.BlockPos(0, 1, 0));
            net.minecraft.core.BlockPos b = h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2));
            String box = a.getX() + " " + a.getY() + " " + a.getZ() + " " + b.getX() + " " + b.getY() + " " + b.getZ();
            var level = h.getLevel();
            var chestPos = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
            level.setBlockAndUpdate(chestPos, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
            ((net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(chestPos))
                .setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 3));

            run(h, source, "fill " + box + " minecraft:stone");
            check(level.getBlockState(chestPos).is(net.minecraft.world.level.block.Blocks.STONE), "the fill ran");
            run(h, source, "setblock " + a.getX() + " " + a.getY() + " " + a.getZ() + " minecraft:gold_block");
            run(h, source, "bettercommands undo");
            check(level.getBlockState(a).is(net.minecraft.world.level.block.Blocks.STONE), "undo reverts the setblock first");
            run(h, source, "bettercommands undo");
            check(level.getBlockState(a).isAir(), "then the fill");
            var chest = level.getBlockEntity(chestPos);
            check(chest instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c && c.getItem(0).getCount() == 3,
                "the chest and its items come back");
            messages.clear();
            run(h, source, "bettercommands undo");
            check(messages.stream().anyMatch(m -> m.getString().startsWith("Nothing to undo")), "history runs out");

            net.minecraft.core.BlockPos dest = h.absolutePos(new net.minecraft.core.BlockPos(4, 1, 0));
            level.setBlockAndUpdate(a, net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK.defaultBlockState());
            run(h, source, "clone " + box + " " + dest.getX() + " " + dest.getY() + " " + dest.getZ() + " replace move");
            check(level.getBlockState(dest).is(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK) && level.getBlockState(a).isAir(),
                "the clone moved the block");
            run(h, source, "bettercommands undo");
            check(level.getBlockState(a).is(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK)
                && !level.getBlockState(dest).is(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK), "undo reverts both regions");
            level.setBlockAndUpdate(a, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(chestPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void riskyCommandsAskFirst(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            List<Component> messages = new ArrayList<>();
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(PermissionSet.ALL_PERMISSIONS).withSource(recorder(messages));
            BetterCommandsConfig.usability().confirmKillAbove = 2;
            for (int i = 0; i < 3; i++) {
                h.spawn(net.minecraft.world.entity.EntityTypes.PIG, new net.minecraft.core.BlockPos(1, 1, 1)).addTag("bc_risky");
            }
            run(h, source, "kill @e[tag=bc_risky]");
            check(messages.stream().anyMatch(m -> m.getString().contains("Run the same command again")), "kill asks first, got " + messages);
            check(h.getLevel().getEntities(net.minecraft.world.entity.EntityTypes.PIG, e -> e.entityTags().contains("bc_risky")).size() == 3,
                "nothing died yet");
            run(h, source, "kill @e[tag=bc_risky]");
            check(h.getLevel().getEntities(net.minecraft.world.entity.EntityTypes.PIG,
                e -> e.isAlive() && e.entityTags().contains("bc_risky")).isEmpty(), "running it again confirms");

            for (int i = 0; i < 3; i++) {
                h.spawn(net.minecraft.world.entity.EntityTypes.PIG, new net.minecraft.core.BlockPos(1, 1, 1)).addTag("bc_risky2");
            }
            TestCommands.execute(source(h), "kill @e[tag=bc_risky2]");
            check(h.getLevel().getEntities(net.minecraft.world.entity.EntityTypes.PIG,
                e -> e.isAlive() && e.entityTags().contains("bc_risky2")).isEmpty(), "non-player sources aren't asked");
        });
    }

    private interface Body {
        void run() throws Exception;
    }

    private static void withDefaults(GameTestHelper h, Body body) throws Exception {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        UsabilitySettings saved = config.usability;
        config.usability = new UsabilitySettings();
        try {
            body.run();
        } finally {
            config.usability = saved;
        }
        h.succeed();
    }

    /** Runs a command the way chat does, so errors are reported to the source instead of thrown. */
    static void run(GameTestHelper h, CommandSourceStack source, String command) {
        h.getLevel().getServer().getCommands().performPrefixedCommand(source, command);
    }

    static CommandSource recorder(List<Component> messages) {
        return new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                messages.add(message);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
    }

    private static boolean saysFix(List<Component> messages, String fixed) {
        return messages.stream().anyMatch(message -> message.getString().startsWith("Did you mean")
            && suggests(message, fixed));
    }

    /** Whether any part of the message, at any depth, puts {@code command} in the chat box when clicked. */
    static boolean suggests(Component message, String command) {
        if (message.getStyle().getClickEvent()
            instanceof net.minecraft.network.chat.ClickEvent.SuggestCommand(String suggested)
            && suggested.equals(command)) {
            return true;
        }
        return message.getSiblings().stream().anyMatch(part -> suggests(part, command));
    }

    static CommandSourceStack source(GameTestHelper h) {
        return h.getLevel().getServer().createCommandSourceStack()
            .withLevel(h.getLevel())
            .withPosition(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 1, 0.5)))
            .withPermission(PermissionSet.ALL_PERMISSIONS)
            .withSuppressedOutput();
    }

    static boolean fails(CommandSourceStack source, String command) {
        try {
            TestCommands.execute(source, command);
            return false;
        } catch (CommandSyntaxException expected) {
            return true;
        }
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
