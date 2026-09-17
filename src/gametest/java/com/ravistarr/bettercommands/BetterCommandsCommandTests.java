package com.ravistarr.bettercommands;

import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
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
        var dispatcher = h.getLevel().getServer().getCommands().getDispatcher();
        BetterEnchantCommandConfig config = BetterEnchantCommandConfig.get();
        int originalRadius = config.maxEffectRadius;

        check(h, dispatcher.execute("bettercommands enchant maxEffectRadius", source) == 1, "Read command failed");

        check(h, dispatcher.execute("bettercommands enchant maxEffectRadius 128", source) == 1, "Set command failed");
        check(h, config.effectRadiusLimit() == 128, "Config value not applied after set");

        check(h, dispatcher.execute("bettercommands enchant removeAnvilCostLimit", source) == 1, "Toggle command failed");
        check(h, config.removeAnvilCostLimit, "Toggle did not flip value");
        config.removeAnvilCostLimit = false;

        dispatcher.execute("bettercommands enchant maxEffectRadius " + originalRadius, source);
        check(h, config.effectRadiusLimit() == Math.clamp(originalRadius, 16, 256), "Restore failed");
        h.succeed();
    }

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
