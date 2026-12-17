package com.ravistarr.bettercommands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.attribute.AttributeSync;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Each test runs synchronously and restores the shared config before it returns,
 * so tests never observe each other's settings.
 */
public final class AttributeLimitTests {
    @SuppressWarnings("removal")
    @GameTest
    public void attributeCommandGoesPastVanillaCaps(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            run(h, player, "attribute @s minecraft:max_health base set 5000");
            run(h, player, "attribute @s minecraft:scale base set 0.02");
            run(h, player, "attribute @s minecraft:block_interaction_range base set 200");
            check(player.getMaxHealth() == 5000f, "max_health should exceed vanilla 1024, was " + player.getMaxHealth());
            check(player.getAttributeValue(Attributes.SCALE) == 0.02, "scale should go below vanilla 0.0625");
            check(player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) == 200, "interaction range should exceed 64");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void ceilingsAndLockedAttributesHold(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            run(h, player, "bettercommands attribute minecraft:step_height max 100000");
            run(h, player, "attribute @s minecraft:step_height base set 100000");
            check(player.getAttributeValue(Attributes.STEP_HEIGHT) == 256, "step_height must stop at its ceiling");

            run(h, player, "attribute @s minecraft:scale base set 0");
            check(player.getAttributeValue(Attributes.SCALE) == 0.01, "scale must stop at the configured minimum");

            boolean rejected = false;
            try {
                run(h, player, "bettercommands attribute minecraft:knockback_resistance max 5");
            } catch (CommandSyntaxException expected) {
                rejected = true;
            }
            check(rejected, "locked attributes must not be overridable");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void settingsCommandAppliesImmediately(GameTestHelper h) throws Exception {
        withDefaults(h, () -> {
            ServerPlayer player = h.makeMockServerPlayerInLevel();
            run(h, player, "attribute @s minecraft:max_health base set 5000");

            run(h, player, "bettercommands attribute minecraft:max_health reset");
            check(player.getMaxHealth() == 1024f, "reset should restore vanilla's cap without a relog");

            run(h, player, "bettercommands attribute minecraft:max_health max 3000");
            check(player.getMaxHealth() == 3000f, "new max should apply to loaded entities");

            run(h, player, "bettercommands attribute enabled false");
            check(player.getMaxHealth() == 1024f, "disabling should restore every vanilla cap");
            check(player.getHealth() <= 1024f, "health must not exceed the new maximum");
        });
    }

    @SuppressWarnings("removal")
    @GameTest
    public void settingsCommandNeedsOperatorPermission(GameTestHelper h) throws Exception {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        CommandSourceStack source = player.createCommandSourceStack()
            .withPermission(PermissionSet.NO_PERMISSIONS).withSuppressedOutput();
        boolean denied = false;
        try {
            dispatcher(h).execute("bettercommands attribute enabled false", source);
        } catch (CommandSyntaxException expected) {
            denied = true;
        }
        check(denied && BetterCommandsConfig.attributes().enabled, "players without permission must not change settings");
        h.succeed();
    }

    private interface Body {
        void run() throws Exception;
    }

    /** Runs {@code body} with the default attribute settings and restores the previous ones after. */
    private static void withDefaults(GameTestHelper h, Body body) throws Exception {
        BetterCommandsConfig.AttributeSettings settings = BetterCommandsConfig.attributes();
        boolean enabled = settings.enabled;
        Map<String, BetterCommandsConfig.Limit> limits = new LinkedHashMap<>(settings.limits);
        settings.enabled = true;
        settings.limits = BetterCommandsConfig.AttributeSettings.defaultLimits();
        AttributeSync.apply(h.getLevel().getServer());
        try {
            body.run();
        } finally {
            settings.enabled = enabled;
            settings.limits = limits;
            BetterCommandsConfig.get().save();
            AttributeSync.apply(h.getLevel().getServer());
        }
        h.succeed();
    }

    private static void run(GameTestHelper h, ServerPlayer player, String command) throws CommandSyntaxException {
        CommandSourceStack source = player.createCommandSourceStack()
            .withPermission(PermissionSet.ALL_PERMISSIONS).withSuppressedOutput();
        dispatcher(h).execute(command, source);
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher(GameTestHelper h) {
        return h.getLevel().getServer().getCommands().getDispatcher();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
