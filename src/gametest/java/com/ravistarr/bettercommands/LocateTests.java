package com.ravistarr.bettercommands;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.BetterCommandsConfig.LocateSettings;
import com.ravistarr.bettercommands.locate.BetterLocateCommand;
import com.ravistarr.bettercommands.locate.LocateResults;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.TimeUnit;

/** /locate: ranges and their limits, background biome search, the direction and POI search. */
public final class LocateTests {
    @GameTest
    public void directionAndDistanceAreReported(GameTestHelper h) {
        BlockPos o = BlockPos.ZERO;
        check(LocateResults.direction(o, new BlockPos(0, 0, -100)).equals("north"), "-Z is north");
        check(LocateResults.direction(o, new BlockPos(100, 0, 0)).equals("east"), "+X is east");
        check(LocateResults.direction(o, new BlockPos(100, 0, 100)).equals("south-east"), "+X+Z is south-east");
        check(LocateResults.direction(o, new BlockPos(-100, 0, -90)).equals("north-west"), "-X-Z is north-west");
        check(LocateResults.direction(o, new BlockPos(-100, 0, 5)).equals("west"), "mostly -X is west");
        check(LocateResults.direction(o, new BlockPos(0, 50, 0)).equals("here"), "same column is here");
        // Vanilla squares ints here, which overflows past about 46,000 blocks.
        check(LocateResults.distance(o, new BlockPos(60_000, 0, 0), false) == 60_000, "no overflow at long range");
        check(LocateResults.distance(o, new BlockPos(3, 4, 0), true) == 5, "includes height when asked");
        h.succeed();
    }

    @GameTest
    public void rangesAreClampedAndCheckable(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            LocateSettings settings = BetterCommandsConfig.locate();
            settings.structureRadius = 5;
            settings.maxBiomeRadius = 999_999;
            settings.poiRadius = 5000;
            check(settings.structure() == LocateSettings.VANILLA_STRUCTURE_RADIUS, "never below vanilla");
            check(settings.maxBiome() == LocateSettings.BIOME_CEILING, "never above the ceiling");
            check(settings.poi() == settings.maxPoi(), "the default range stays within the max");
            settings.maxBiomeRadius = 25_600;

            CommandSourceStack source = source(h);
            String biome = biomeHere(h);
            check(TestCommands.execute(source, "locate biome " + biome) >= 0, "finds the biome it stands in");
            check(TestCommands.execute(source, "locate biome " + biome + " 64") >= 0, "a range can be given");
            check(fails(source, "locate biome " + biome + " 40000"), "a range above the max is refused");

            settings.enabled = false;
            check(TestCommands.execute(source, "locate biome " + biome) >= 0, "plain /locate works when off");
            check(fails(source, "locate biome " + biome + " 64"), "a range needs the module");
        });
    }

    @GameTest
    public void biomesAreFoundInTheBackground(GameTestHelper h) throws Exception {
        Holder<Biome> here = h.getLevel().getBiome(h.absolutePos(BlockPos.ZERO));
        var found = BetterLocateCommand.findBiomeInBackground(h.getLevel(), here::equals,
            h.absolutePos(BlockPos.ZERO), 6400).get(30, TimeUnit.SECONDS);
        check(found != null && found.getSecond().equals(here), "the background search finds the biome");
        h.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest
    public void playersSearchBiomesWithoutWaiting(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            player.setPos(h.absoluteVec(new Vec3(0.5, 1, 0.5)));
            CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
            check(TestCommands.execute(source, "locate biome " + biomeHere(h)) == 1,
                "a player's biome search starts in the background and returns at once");
        });
    }

    @GameTest
    public void pointsOfInterestAreFound(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            h.setBlock(new BlockPos(1, 1, 1), Blocks.BELL);
            int distance = TestCommands.execute(source(h), "locate poi minecraft:meeting 64");
            check(distance <= 2, "the bell next to the test is the nearest meeting point, got " + distance);
        });
    }

    private interface Body {
        void run() throws Exception;
    }

    private static void withDefaults(GameTestHelper h, Body body) throws Exception {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        LocateSettings saved = config.locate;
        config.locate = new LocateSettings();
        try {
            body.run();
        } finally {
            config.locate = saved;
        }
        h.succeed();
    }

    private static String biomeHere(GameTestHelper h) {
        return h.getLevel().getBiome(h.absolutePos(BlockPos.ZERO)).getRegisteredName();
    }

    private static CommandSourceStack source(GameTestHelper h) {
        return h.getLevel().getServer().createCommandSourceStack()
            .withLevel(h.getLevel())
            .withPosition(h.absoluteVec(new Vec3(0.5, 1, 0.5)))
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

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
