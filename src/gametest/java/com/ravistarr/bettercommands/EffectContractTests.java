package com.ravistarr.bettercommands;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.NumeralStyle;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.predicates.MobEffectsPredicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.List;
import java.util.Optional;

public final class EffectContractTests {
    @GameTest
    public void effectCommandAcceptsFullWidthAmplifiers(GameTestHelper helper) {
        @SuppressWarnings("removal")
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack().withEntity(player);

        helper.getLevel().getServer().getCommands().performPrefixedCommand(
            source,
            "effect give @s minecraft:speed 30 256 true"
        );
        check(helper, player.getEffect(MobEffects.SPEED) != null, "Finite /effect did not apply");
        check(helper, player.getEffect(MobEffects.SPEED).getAmplifier() == 256, "Finite /effect lost amplifier 256");

        helper.getLevel().getServer().getCommands().performPrefixedCommand(
            source,
            "effect give @s minecraft:speed 30 1000 true"
        );
        check(helper, player.getEffect(MobEffects.SPEED).getAmplifier() == 1_000, "Finite /effect lost amplifier 1000");

        helper.getLevel().getServer().getCommands().performPrefixedCommand(
            source,
            "effect give @s minecraft:strength infinite 2147483647 true"
        );
        MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
        check(helper, strength != null && strength.isInfiniteDuration(), "Infinite /effect did not apply");
        check(helper, strength.getAmplifier() == Integer.MAX_VALUE, "Infinite /effect lost maximum amplifier");
        helper.succeed();
    }

    @GameTest
    public void badOmenUsesTheNormalEffectCommand(GameTestHelper helper) {
        @SuppressWarnings("removal")
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack().withEntity(player);

        helper.getLevel().getServer().getCommands().performPrefixedCommand(
            source,
            "effect give @s minecraft:bad_omen 600 1000 true"
        );

        MobEffectInstance badOmen = player.getEffect(MobEffects.BAD_OMEN);
        check(helper, badOmen != null, "Normal /effect give did not apply Bad Omen");
        check(helper, badOmen.getAmplifier() == 1_000, "Normal /effect give lost the Bad Omen amplifier");
        helper.succeed();
    }

    @GameTest
    public void effectCommandTreeHasNoByteAmplifierBound(GameTestHelper helper) {
        CommandNode<CommandSourceStack> root = TestCommands.dispatcher().getRoot();
        CommandNode<CommandSourceStack> effect = child(root, "effect", helper);
        CommandNode<CommandSourceStack> give = child(effect, "give", helper);
        CommandNode<CommandSourceStack> targets = child(give, "targets", helper);
        CommandNode<CommandSourceStack> effectArgument = child(targets, "effect", helper);

        assertAmplifierMaximum(child(child(effectArgument, "seconds", helper), "amplifier", helper), helper);
        assertAmplifierMaximum(child(child(effectArgument, "infinite", helper), "amplifier", helper), helper);
        helper.succeed();
    }

    @GameTest
    public void everyRegisteredEffectRoundTripsAtIntegerMax(GameTestHelper helper) {
        var registryAccess = helper.getLevel().registryAccess();
        var effects = registryAccess.lookupOrThrow(Registries.MOB_EFFECT);
        var ops = registryAccess.createSerializationContext(JsonOps.INSTANCE);

        effects.listElements().forEach(effect -> {
            MobEffectInstance hidden = new MobEffectInstance(effect, 40, 256);
            MobEffectInstance value = new MobEffectInstance(effect, 200, Integer.MAX_VALUE, false, true, true, hidden);

            var encoded = MobEffectInstance.CODEC.encodeStart(ops, value).getOrThrow();
            MobEffectInstance decoded = MobEffectInstance.CODEC.parse(ops, encoded).getOrThrow();
            check(helper, decoded.getAmplifier() == Integer.MAX_VALUE, "Map codec lost amplifier for " + effect);
            assertHiddenAmplifier(helper, encoded, 256, "Map codec", effect.toString());
            assertHiddenAmplifier(
                helper,
                MobEffectInstance.CODEC.encodeStart(ops, decoded).getOrThrow(),
                256,
                "Map codec decode",
                effect.toString()
            );

            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
            try {
                MobEffectInstance.STREAM_CODEC.encode(buffer, value);
                MobEffectInstance streamed = MobEffectInstance.STREAM_CODEC.decode(buffer);
                check(helper, streamed.getAmplifier() == Integer.MAX_VALUE, "Stream codec lost amplifier for " + effect);
                assertHiddenAmplifier(
                    helper,
                    MobEffectInstance.CODEC.encodeStart(ops, streamed).getOrThrow(),
                    256,
                    "Stream codec",
                    effect.toString()
                );
            } finally {
                buffer.release();
            }

            MobEffectInstance potionValue = new MobEffectInstance(effect, 200, Integer.MAX_VALUE, false, true, true);
            PotionContents contents = new PotionContents(Optional.empty(), Optional.empty(), List.of(potionValue), Optional.empty());
            var potionJson = PotionContents.CODEC.encodeStart(ops, contents).getOrThrow();
            PotionContents potionCopy = PotionContents.CODEC.parse(ops, potionJson).getOrThrow();
            check(
                helper,
                potionCopy.customEffects().getFirst().getAmplifier() == Integer.MAX_VALUE,
                "Potion component lost amplifier for " + effect
            );
        });
        helper.succeed();
    }

    @GameTest
    public void predicatesMatchFullWidthAmplifiers(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, 2, 2, 2);
        cow.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, Integer.MAX_VALUE));

        var instancePredicate = new MobEffectsPredicate.MobEffectInstancePredicate(
            MinMaxBounds.Ints.exactly(Integer.MAX_VALUE),
            MinMaxBounds.Ints.ANY,
            Optional.empty(),
            Optional.empty()
        );
        var predicate = MobEffectsPredicate.Builder.effects()
            .and(MobEffects.SPEED, instancePredicate)
            .build();

        check(helper, predicate.matches(cow), "Predicate did not match the maximum amplifier");

        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var encoded = MobEffectsPredicate.CODEC.encodeStart(ops, predicate).getOrThrow();
        var decoded = MobEffectsPredicate.CODEC.parse(ops, encoded).getOrThrow();
        check(helper, decoded.matches(cow), "Predicate codec lost the maximum amplifier");
        helper.succeed();
    }

    @GameTest
    public void updatePacketKeepsFullAmplifier(GameTestHelper helper) {
        MobEffectInstance effect = new MobEffectInstance(MobEffects.SPEED, 200, Integer.MAX_VALUE);
        check(helper, effect.toString().contains("x 2147483648"), "Diagnostic effect level overflowed");
        ClientboundUpdateMobEffectPacket packet = new ClientboundUpdateMobEffectPacket(42, effect, false);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            ClientboundUpdateMobEffectPacket.STREAM_CODEC.encode(buffer, packet);
            ClientboundUpdateMobEffectPacket decoded = ClientboundUpdateMobEffectPacket.STREAM_CODEC.decode(buffer);
            check(helper, decoded.getEffectAmplifier() == Integer.MAX_VALUE, "Update packet lost full amplifier");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    @GameTest
    public void potionColorsRemainStableAtExtremeAmplifiers(GameTestHelper helper) {
        int normal = PotionContents.getColorOptional(List.of(new MobEffectInstance(MobEffects.SPEED, 200, 0))).orElseThrow();
        int extreme = PotionContents.getColorOptional(List.of(new MobEffectInstance(MobEffects.SPEED, 200, Integer.MAX_VALUE))).orElseThrow();
        check(helper, normal == extreme, "Single-effect color changed at an extreme amplifier");
        helper.succeed();
    }

    @GameTest
    public void effectLabelsUseConfiguredNumeralStyle(GameTestHelper helper) {
        BetterCommandsConfig config = BetterCommandsConfig.get();
        NumeralStyle previous = config.numeralStyle;
        try {
            config.numeralStyle = NumeralStyle.ROMAN;
            check(
                helper,
                PotionContents.getPotionDescription(MobEffects.SPEED, 4).getString().endsWith(" V"),
                "Roman level V was not rendered"
            );
            check(
                helper,
                PotionContents.getPotionDescription(MobEffects.SPEED, Integer.MAX_VALUE)
                    .getString()
                    .endsWith(" 2147483648"),
                "Extreme Roman level did not safely fall back to Arabic"
            );

            config.numeralStyle = NumeralStyle.ARABIC;
            check(
                helper,
                PotionContents.getPotionDescription(MobEffects.SPEED, 4).getString().endsWith(" 5"),
                "Arabic level 5 was not rendered"
            );
        } finally {
            config.numeralStyle = previous;
        }
        helper.succeed();
    }

    private static CommandNode<CommandSourceStack> child(
        CommandNode<CommandSourceStack> parent,
        String name,
        GameTestHelper helper
    ) {
        CommandNode<CommandSourceStack> child = parent.getChild(name);
        check(helper, child != null, "Missing command node " + name);
        return child;
    }

    private static void assertAmplifierMaximum(CommandNode<CommandSourceStack> node, GameTestHelper helper) {
        check(helper, node instanceof ArgumentCommandNode<?, ?>, "Amplifier node is not an argument");
        // Since 26.4 the bounds are private to Mojang's IntegerArgument, so check what it accepts instead.
        var type = ((ArgumentCommandNode<?, ?>) node).getType();
        Object parsed;
        try {
            parsed = type.parse(new com.mojang.brigadier.StringReader(Integer.toString(Integer.MAX_VALUE)));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            parsed = null;
        }
        check(helper, Integer.valueOf(Integer.MAX_VALUE).equals(parsed), "Amplifier still has a command maximum");
    }

    private static void assertHiddenAmplifier(
        GameTestHelper helper,
        JsonElement encoded,
        int expected,
        String path,
        String effect
    ) {
        JsonElement hidden = encoded.getAsJsonObject().get("hidden_effect");
        check(helper, hidden != null && hidden.isJsonObject(), path + " lost hidden effect for " + effect);
        JsonElement amplifier = hidden.getAsJsonObject().get("amplifier");
        check(
            helper,
            amplifier != null && amplifier.getAsInt() == expected,
            path + " lost hidden amplifier " + expected + " for " + effect
        );
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
