package com.ravistarr.betterenchantcommand;

import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfigScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import net.minecraft.world.phys.Vec2;

public class EnchantmentClientTests implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            context.runOnClient(client -> {
                try {
                    var player = client.player;
                    var crouching = LocalPlayer.class.getDeclaredField("crouching");
                    crouching.setAccessible(true);
                    crouching.setBoolean(player, true);
                    var attribute = player.getAttribute(Attributes.SNEAKING_SPEED);
                    var effect = new EnchantmentAttributeEffect(Identifier.parse("test:swift_sneak"), Attributes.SNEAKING_SPEED,
                            LevelBasedValue.perLevel(0.15f), AttributeModifier.Operation.ADD_VALUE);
                    attribute.addTransientModifier(effect.getModifier(10, EquipmentSlot.LEGS));
                    var method = LocalPlayer.class.getDeclaredMethod("modifyInput", Vec2.class);
                    method.setAccessible(true);
                    var input = (Vec2) method.invoke(player, new Vec2(0, 1));
                    if (input.length() <= 1.5f) throw new AssertionError("Swift Sneak input still clamped to walking speed");
                    attribute.removeModifier(effect.getModifier(10, EquipmentSlot.LEGS).id());
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            context.setScreen(() -> new BetterEnchantCommandConfigScreen(null));
            context.waitForScreen(BetterEnchantCommandConfigScreen.class);
            context.takeScreenshot("betterenchantcommand-settings-26.2");
            context.clickScreenButton("gui.done");
            context.waitForScreen(null);
        }
    }
}
