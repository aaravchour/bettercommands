package com.ravistarr.bettercommands;

import com.ravistarr.bettercommands.config.BetterCommandsConfigScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import com.mojang.blaze3d.platform.InputConstants;

import java.nio.file.Path;

/**
 * Records the screenshots and video frames used on the Modrinth and CurseForge pages. Does nothing
 * unless the {@code BETTERCOMMANDS_GALLERY} environment variable is set:
 *
 * <pre>BETTERCOMMANDS_GALLERY=1 ./gradlew runClientGameTest</pre>
 *
 * Pictures go to {@code build/run/clientGameTest/gallery}, video frames to {@code .../gallery/frames}.
 */
public class GalleryCapture implements FabricClientGameTest {
    private static final Path OUT = Path.of("gallery").toAbsolutePath();
    private static final Path FRAMES = OUT.resolve("frames");
    private int frame;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        if (System.getenv("BETTERCOMMANDS_GALLERY") == null) {
            return;
        }
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(client -> client.options.guiScale().set(3));
        try (var world = ctx.worldBuilder()
            .setUseConsistentSettings(false)
            .adjustSettings(settings -> {
                settings.setSeed(System.getenv().getOrDefault("BETTERCOMMANDS_GALLERY_SEED", "ravistarr"));
                settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                settings.setDifficulty(Difficulty.EASY);
                settings.setAllowCommands(true);
            })
            .create()) {
            TestServerContext server = world.getServer();
            this.server = server;
            server.runCommand("time set 1000");
            server.runCommand("gamerule advance_time false");
            server.runCommand("gamerule advance_weather false");
            server.runCommand("weather clear");
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamerule log_admin_commands false");
            server.runCommand("advancement grant @a everything");
            server.runCommand("recipe give @a *");
            // Stand somewhere flat and green.
            BlockPos spot = server.computeOnServer(s -> {
                ServerLevel level = s.overworld();
                var found = level.findClosestBiome3d(biome -> biome.is(Biomes.PLAINS),
                    level.getRespawnData().pos(), 6400, 32, 64);
                BlockPos pos = found == null ? level.getRespawnData().pos() : found.getFirst();
                level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                return pos.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()));
            });
            server.runCommand("tp @a " + spot.getX() + ".5 " + spot.getY() + " " + spot.getZ() + ".5 0 10");
            ctx.waitTicks(200);
            clean(ctx);
            look(ctx, 0, 10);
            ctx.waitTicks(20);

            // Video: summon with plain words, then a typo with its fix.
            typeRecorded(ctx, "summon zombie ^ ^ ^5 with name \"&cBob\" baby noai persistent armor diamond hand iron_sword");
            record(ctx, 20);
            typeRecorded(ctx, "summon skeleton ^-2 ^ ^6 with name \"&bSteve\" noai persistent armor golden glowing");
            record(ctx, 20);
            typeRecorded(ctx, "summon pig ^2 ^ ^6 with name \"&dPorkchop\" noai persistent scale 2");
            record(ctx, 30);
            shot(ctx, "summon");

            clean(ctx);
            typeRecorded(ctx, "gamrule keep_inventory true");
            openChat(ctx);
            record(ctx, 30);
            shot(ctx, "did-you-mean");
            closeChat(ctx);

            clean(ctx);
            typeRecorded(ctx, "give @s minecraft:diamon_sword");
            openChat(ctx);
            record(ctx, 30);
            shot(ctx, "did-you-mean-item");
            closeChat(ctx);

            // Video: a big /give that spills into shulker boxes.
            clean(ctx);
            look(ctx, 0, 40);
            // Creative voids what doesn't fit, as in vanilla; survival shows the shulker boxes.
            server.runCommand("gamemode survival @a");
            ctx.waitTicks(5);
            clean(ctx);
            typeRecorded(ctx, "give @s diamond 50000");
            record(ctx, 10);
            standAt(ctx, server, spot.getX(), spot.getZ() - 1, 0, 38);
            record(ctx, 30);
            shot(ctx, "give");
            server.runCommand("kill @e[type=item]");
            server.runCommand("clear @a");
            server.runCommand("gamemode creative @a");
            standAt(ctx, server, spot.getX(), spot.getZ(), 0, 10);
            clean(ctx);

            // Video: build, then undo.
            clean(ctx);
            typeRecorded(ctx, "fill ^-4 ^ ^8 ^4 ^5 ^14 glass hollow");
            record(ctx, 20);
            shot(ctx, "fill");
            typeRecorded(ctx, "bettercommands undo");
            record(ctx, 25);
            shot(ctx, "undo");

            clean(ctx);
            run(ctx, "help summon");
            openChat(ctx);
            shot(ctx, "help");
            closeChat(ctx);

            clean(ctx);
            run(ctx, "gamerule keepInventory true");
            run(ctx, "effect give @s speed 5m 1 true");
            run(ctx, "weather rain 10m");
            run(ctx, "execute if entities @e[type=zombie,distance=..20] 1.. run say Zombies nearby!");
            run(ctx, "execute if chance 0.5 run say Heads!");
            ctx.waitTicks(10);
            openChat(ctx);
            shot(ctx, "easier");
            closeChat(ctx);
            server.runCommand("weather clear");
            server.runCommand("effect clear @a");

            clean(ctx);
            run(ctx, "locate structure village_plains");
            run(ctx, "locate biome cherry_grove");
            ctx.waitTicks(200);
            openChat(ctx);
            shot(ctx, "locate");
            closeChat(ctx);

            clean(ctx);
            BlockPos steve = server.computeOnServer(s -> s.overworld().getEntities(EntityTypes.SKELETON, e -> true)
                .stream().findFirst().map(e -> e.blockPosition()).orElse(spot.offset(-2, 0, 6)));
            ctx.getInput().lookAt(steve.above());
            ctx.waitTicks(5);
            run(ctx, "bettercommands copy");
            ctx.waitTicks(10);
            openChat(ctx);
            shot(ctx, "copy");
            closeChat(ctx);

            look(ctx, 0, 10);
            ctx.setScreen(() -> BetterCommandsConfigScreen.of(null));
            ctx.waitTicks(10);
            shot(ctx, "settings");
            ctx.runOnClient(client -> {
                for (var child : java.util.List.copyOf(client.gui.screen().children())) {
                    if (child instanceof net.minecraft.client.gui.components.AbstractButton button
                        && button.getMessage().getString().equals("Easier Commands")) {
                        button.onPress(new net.minecraft.client.input.KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
                        break;
                    }
                }
            });
            ctx.waitTicks(10);
            shot(ctx, "settings-usability");
            ctx.setScreen(() -> null);
            ctx.waitForScreen(null);
        }
    }

    /** Teleports the player onto the ground at x, z, facing yaw/pitch. */
    private void standAt(ClientGameTestContext ctx, TestServerContext server, int x, int z, float yaw, float pitch) {
        // Teleport without a command, so nothing is printed in chat.
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            for (var player : s.getPlayerList().getPlayers()) {
                player.teleportTo(level, x + 0.5, y, z + 0.5, java.util.Set.of(), yaw, pitch, true);
            }
        });
        ctx.waitTicks(10);
    }

    /** Clears chat and pop-ups so a shot shows only what it is about. */
    private void clean(ClientGameTestContext ctx) {
        if (server != null) {
            server.runCommand("kill @e[type=item]");
        }
        ctx.waitTicks(2);
        ctx.runOnClient(client -> {
            client.gui.hud.getChat().clearMessages(false);
            client.gui.toastManager().clear();
        });
        ctx.waitTicks(2);
    }

    private void look(ClientGameTestContext ctx, float yaw, float pitch) {
        ctx.runOnClient(client -> {
            client.player.setYRot(yaw);
            client.player.setXRot(pitch);
        });
        ctx.waitTicks(5);
    }

    private void run(ClientGameTestContext ctx, String command) {
        ctx.runOnClient(client -> client.getConnection().sendCommand(command));
        ctx.waitTicks(5);
    }

    /** Types a command into chat a few characters at a time, recording frames, then runs it. */
    private void typeRecorded(ClientGameTestContext ctx, String command) {
        ctx.setScreen(() -> new ChatScreen("/", false));
        ctx.waitForScreen(ChatScreen.class);
        record(ctx, 4);
        for (int i = 0; i < command.length(); i += 2) {
            ctx.getInput().typeChars(command.substring(i, Math.min(command.length(), i + 2)));
            frame(ctx);
        }
        record(ctx, 8);
        ctx.getInput().pressKey(InputConstants.KEY_RETURN);
        ctx.waitForScreen(null);
    }

    private void openChat(ClientGameTestContext ctx) {
        ctx.setScreen(() -> new ChatScreen("", false));
        ctx.waitForScreen(ChatScreen.class);
        ctx.waitTicks(2);
    }

    private void closeChat(ClientGameTestContext ctx) {
        ctx.setScreen(() -> null);
        ctx.waitForScreen(null);
    }

    /** Records a frame every other tick. */
    private void record(ClientGameTestContext ctx, int frames) {
        for (int i = 0; i < frames; i++) {
            ctx.waitTicks(2);
            frame(ctx);
        }
    }

    private void frame(ClientGameTestContext ctx) {
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("frame_%05d", frame++))
            .disableCounterPrefix().withDestinationDir(FRAMES));
    }

    private void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(OUT));
    }
}
