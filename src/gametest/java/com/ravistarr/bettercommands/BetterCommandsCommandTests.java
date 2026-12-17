package com.ravistarr.bettercommands;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTestHelper;

public final class BetterCommandsCommandTests {
    @SuppressWarnings("removal")
    @GameTest
    public void enchantSettingsReadAndSetRoundTrip(GameTestHelper h) throws Exception {
        var player = h.makeMockServerPlayerInLevel();
        CommandSourceStack source = player.createCommandSourceStack()
            .withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS)
            .withSuppressedOutput();
        BetterCommandsConfig.Enchantments config = BetterCommandsConfig.enchantments();
        int originalRadius = config.maxEffectRadius;

        check(h, TestCommands.execute(source, "bettercommands enchant maxEffectRadius") == 1, "Read command failed");

        check(h, TestCommands.execute(source, "bettercommands enchant maxEffectRadius 128") == 1, "Set command failed");
        check(h, config.effectRadiusLimit() == 128, "Config value not applied after set");

        check(h, TestCommands.execute(source, "bettercommands enchant removeAnvilCostLimit") == 1, "Toggle command failed");
        check(h, config.removeAnvilCostLimit, "Toggle did not flip value");
        config.removeAnvilCostLimit = false;

        TestCommands.execute(source, "bettercommands enchant maxEffectRadius " + originalRadius);
        check(h, config.effectRadiusLimit() == Math.clamp(originalRadius, 16, 256), "Restore failed");
        h.succeed();
    }

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
