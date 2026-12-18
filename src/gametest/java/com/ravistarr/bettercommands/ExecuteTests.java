package com.ravistarr.bettercommands;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.List;

/** /execute: the raised if|unless blocks limit and the entities, chance and gamerule conditions. */
public final class ExecuteTests {
    /** 10 x 330 x 10 = 33000 blocks: just over vanilla's 32768, within one chunk column. */
    private static String compareOver32768(GameTestHelper h) {
        BlockPos start = h.absolutePos(BlockPos.ZERO);
        int x = start.getX();
        int z = start.getZ();
        return "execute if blocks " + x + " -60 " + z + " " + (x + 9) + " 269 " + (z + 9) + " "
            + x + " -60 " + z + " all";
    }

    @GameTest
    public void blocksLimitFollowsTheGameRule(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            String command = compareOver32768(h);
            check(fails(source, command), "33000 blocks exceed the default max_block_modifications of 32768");

            withRule(h, GameRules.MAX_BLOCK_MODIFICATIONS, 40_000, () -> {
                check(TestCommands.execute(source, command) == 33000, "the region matches itself, block for block");

                BetterCommandsConfig.execute().enabled = false;
                check(fails(source, command), "vanilla's 32768 applies when the module is off");

                BetterCommandsConfig.execute().enabled = true;
                BetterCommandsConfig.execute().maxBlocksCompared = 100;
                check(fails(source, command), "a configured limit overrides the game rule, but never below vanilla");
            });

            BetterCommandsConfig.execute().maxBlocksCompared = 50_000;
            check(TestCommands.execute(source, command) == 33000, "a configured limit can raise it on its own");
        });
    }

    @GameTest
    public void entitiesCountsMatchingEntities(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            for (int i = 0; i < 3; i++) {
                h.spawn(EntityTypes.MARKER, new BlockPos(1, 1, 1)).addTag("bc_execute_count");
            }
            String targets = "@e[tag=bc_execute_count]";
            check(TestCommands.execute(source, "execute if entities " + targets + " 3") == 3, "returns the count");
            check(TestCommands.execute(source, "execute if entities " + targets + " 2..") == 3, "ranges work");
            check(fails(source, "execute if entities " + targets + " 4.."), "too few entities fails");
            check(TestCommands.execute(source, "execute unless entities " + targets + " 4..") == 1, "unless inverts");
            check(TestCommands.execute(source, "execute if entities @e[tag=bc_execute_none] 0") == 0,
                "a range can test for none");

            TestCommands.execute(source, "execute if entities " + targets + " 3 run tag " + targets + " add bc_ran");
            long tagged = h.getLevel().getEntities(EntityTypes.MARKER, e -> e.entityTags().contains("bc_ran")).size();
            check(tagged == 3, "the chain continues with run, got " + tagged);
        });
    }

    @GameTest
    public void chanceRollsWithTheGivenProbability(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            check(TestCommands.execute(source, "execute if chance 1") == 1, "a chance of 1 always passes");
            check(fails(source, "execute if chance 0"), "a chance of 0 never passes");
            check(TestCommands.execute(source, "execute unless chance 0") == 1, "unless inverts");
            check(fails(source, "execute if chance 1.5"), "probabilities above 1 are rejected");
            check(TestCommands.execute(source, "execute if chance 1 run say hi") == 1, "the chain continues");

            BetterCommandsConfig.execute().enabled = false;
            check(fails(source, "execute if chance 1"), "the conditions refuse to run when the module is off");
        });
    }

    @GameTest
    public void gameruleComparesTheCurrentValue(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            CommandSourceStack source = source(h);
            boolean keep = h.getLevel().getGameRules().get(GameRules.KEEP_INVENTORY);
            String rule = GameRules.KEEP_INVENTORY.id();
            check(TestCommands.execute(source, "execute if gamerule " + rule + " " + keep) == 1, "matches its value");
            check(fails(source, "execute if gamerule " + rule + " " + !keep), "other value fails");
            check(TestCommands.execute(source, "execute unless gamerule " + rule + " " + !keep) == 1, "unless inverts");
            check(TestCommands.execute(source, "execute if gamerule "
                + GameRules.KEEP_INVENTORY.getIdentifier() + " " + keep) == 1, "the namespaced name works too");

            int speed = h.getLevel().getGameRules().get(GameRules.RANDOM_TICK_SPEED);
            String tick = GameRules.RANDOM_TICK_SPEED.id();
            check(TestCommands.execute(source, "execute if gamerule " + tick + " " + speed) == speed,
                "integer rules return their value");
            check(TestCommands.execute(source, "execute if gamerule " + tick + " .." + (speed + 5)) == speed,
                "integer rules take a range");
            check(fails(source, "execute if gamerule " + tick + " " + (speed + 1) + ".."), "out of range fails");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void conditionsAreSuggested(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            suggests(h, player, "execute if ", "entities");
            suggests(h, player, "execute unless ", "chance");
            suggests(h, player, "execute if ", "gamerule");
            suggests(h, player, "execute if gamerule ", GameRules.KEEP_INVENTORY.id());
            suggests(h, player, "execute if gamerule " + GameRules.KEEP_INVENTORY.id() + " ", "true");
        });
    }

    private interface Body {
        void run() throws Exception;
    }

    /** Runs {@code body} with default /execute settings and restores the previous ones after. */
    private static void withDefaults(GameTestHelper h, Body body) throws Exception {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        BetterCommandsConfig.ExecuteSettings saved = config.execute;
        config.execute = new BetterCommandsConfig.ExecuteSettings();
        try {
            body.run();
        } finally {
            config.execute = saved;
        }
        h.succeed();
    }

    private static <T> void withRule(GameTestHelper h, GameRule<T> rule, T value, Body body) throws Exception {
        MinecraftServer server = h.getLevel().getServer();
        GameRules rules = h.getLevel().getGameRules();
        T saved = rules.get(rule);
        rules.set(rule, value, server);
        try {
            body.run();
        } finally {
            rules.set(rule, saved, server);
        }
    }

    private static CommandSourceStack source(GameTestHelper h) {
        return h.getLevel().getServer().createCommandSourceStack()
            .withLevel(h.getLevel())
            .withPosition(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 1, 0.5)))
            .withPermission(PermissionSet.ALL_PERMISSIONS)
            .withSuppressedOutput();
    }

    private static boolean fails(CommandSourceStack source, String command) {
        try {
            TestCommands.execute(source, command);
            return false;
        } catch (CommandSyntaxException expected) {
            return true;
        }
    }

    private static void suggests(GameTestHelper h, ServerPlayer player, String command, String expected) {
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
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
