package com.ravistarr.bettereffectcommand;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.EncounterAttributeScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.raid.Raid;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class RaidScalingTests {
    @GameTest
    public void raidOmenAccumulatesToIntegerMaxAndPersists(GameTestHelper helper) {
        Raid raid = new Raid(helper.absolutePos(new BlockPos(2, 2, 2)), Difficulty.HARD);
        raid.setRaidOmenLevel(1);
        setIntField(raid, "groupsSpawned", 1);

        @SuppressWarnings("removal")
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.addEffect(new MobEffectInstance(MobEffects.RAID_OMEN, 600, Integer.MAX_VALUE));

        check(helper, raid.absorbRaidOmen(player), "Raid Omen was not absorbed");
        check(helper, raid.getMaxRaidOmenLevel() == Integer.MAX_VALUE, "Raid Omen still had the vanilla level-V cap");
        check(helper, raid.getRaidOmenLevel() == Integer.MAX_VALUE, "Raid Omen addition wrapped instead of saturating");

        JsonElement encoded = Raid.MAP_CODEC.codec().encodeStart(JsonOps.INSTANCE, raid).getOrThrow();
        Raid decoded = Raid.MAP_CODEC.codec().parse(JsonOps.INSTANCE, encoded).getOrThrow();
        check(helper, decoded.getRaidOmenLevel() == Integer.MAX_VALUE, "Raid save codec lost the maximum omen level");
        helper.succeed();
    }

    @GameTest
    public void vanillaAndHighOmenWaveBoundariesStaySafe(GameTestHelper helper) {
        Raid raid = new Raid(helper.absolutePos(new BlockPos(2, 2, 2)), Difficulty.HARD);
        int baseWaves = raid.getNumGroups(Difficulty.HARD);

        raid.setRaidOmenLevel(5);
        setIntField(raid, "groupsSpawned", baseWaves);
        check(helper, invokeBoolean(raid, "hasMoreWaves"), "Level V lost its vanilla bonus wave");
        check(helper, invokeBoolean(raid, "shouldSpawnBonusGroup"), "Level V bonus wave stopped using the bonus composition");
        setIntField(raid, "groupsSpawned", baseWaves + 1);
        check(helper, !invokeBoolean(raid, "hasMoreWaves"), "Level V gained a non-vanilla extra wave");

        raid.setRaidOmenLevel(6);
        setIntField(raid, "groupsSpawned", baseWaves + 1);
        check(helper, invokeBoolean(raid, "hasMoreWaves"), "Level VI did not gain its bounded extra wave");
        check(helper, invokeBoolean(raid, "shouldSpawnBonusGroup"), "Generated wave did not reuse the final composition");
        setIntField(raid, "groupsSpawned", baseWaves + 2);
        check(helper, !invokeBoolean(raid, "hasMoreWaves"), "Level VI exceeded its one generated wave");

        raid.setRaidOmenLevel(Integer.MAX_VALUE);
        int maximumWaves = EffectScaling.raidTotalWaves(
            baseWaves,
            Integer.MAX_VALUE,
            GameplayLimits.RAID_EXTRA_WAVES
        );
        setIntField(raid, "groupsSpawned", maximumWaves - 1);
        check(helper, invokeBoolean(raid, "hasMoreWaves"), "Maximum omen lost its final capped wave");
        check(helper, invokeBoolean(raid, "shouldSpawnBonusGroup"), "Maximum omen attempted an unsafe wave composition");
        assertEveryBonusCompositionIndexIsSafe(helper, raid);
        setIntField(raid, "groupsSpawned", maximumWaves);
        check(helper, !invokeBoolean(raid, "hasMoreWaves"), "Maximum omen exceeded the fixed wave cap");
        helper.succeed();
    }

    @GameTest
    public void raidCombatModifiersAreFiniteStableAndCountedByBossbar(GameTestHelper helper) {
        var vanillaRaider = EntityTypes.PILLAGER.create(helper.getLevel(), EntitySpawnReason.EVENT);
        check(helper, vanillaRaider != null, "Could not create a vanilla raid test entity");
        EncounterAttributeScaling.applyRaid(
            vanillaRaider,
            5,
            GameplayLimits.RAID_HEALTH_MULTIPLIER,
            GameplayLimits.RAID_DAMAGE_MULTIPLIER
        );
        check(
            helper,
            vanillaRaider.getAttribute(Attributes.MAX_HEALTH).getModifier(EncounterAttributeScaling.RAID_HEALTH_MODIFIER_ID) == null,
            "Level V unexpectedly gained a health modifier"
        );

        Raid raid = new Raid(helper.absolutePos(new BlockPos(2, 2, 2)), Difficulty.HARD);
        raid.setRaidOmenLevel(Integer.MAX_VALUE);
        var raider = EntityTypes.PILLAGER.create(helper.getLevel(), EntitySpawnReason.EVENT);
        check(helper, raider != null, "Could not create a raid test entity");

        float vanillaHealth = raider.getMaxHealth();
        double vanillaDamage = raider.getAttributeValue(Attributes.ATTACK_DAMAGE);
        raid.joinRaid(helper.getLevel(), 1, raider, null, true);

        check(helper, Float.isFinite(raider.getMaxHealth()), "Scaled raid health became non-finite");
        check(helper, Double.isFinite(raider.getAttributeValue(Attributes.ATTACK_DAMAGE)), "Scaled raid damage became non-finite");
        check(helper, raider.getMaxHealth() == vanillaHealth * 4.0F, "Raid health did not reach its fixed cap");
        check(helper, raider.getAttributeValue(Attributes.ATTACK_DAMAGE) == vanillaDamage * 3.0, "Raid damage did not reach its fixed cap");
        check(helper, raid.getTotalHealth() == raider.getHealth(), "Boss-bar accounting ran before health scaling");

        raider.setHealth(raider.getMaxHealth() / 2.0F);
        EncounterAttributeScaling.applyRaid(
            raider,
            Integer.MAX_VALUE,
            GameplayLimits.RAID_HEALTH_MULTIPLIER,
            GameplayLimits.RAID_DAMAGE_MULTIPLIER
        );
        check(helper, raider.getHealth() == raider.getMaxHealth() / 2.0F, "Idempotent scaling healed an existing raider");
        check(
            helper,
            raider.getAttribute(Attributes.MAX_HEALTH).getModifier(EncounterAttributeScaling.RAID_HEALTH_MODIFIER_ID) != null,
            "Stable raid health modifier was missing"
        );
        check(
            helper,
            raider.getAttribute(Attributes.ATTACK_DAMAGE).getModifier(EncounterAttributeScaling.RAID_DAMAGE_MODIFIER_ID) != null,
            "Stable raid damage modifier was missing"
        );
        helper.succeed();
    }

    @GameTest
    public void raidEquipmentOddsRemainVanillaThenReachOneHundredPercent(GameTestHelper helper) {
        Raid raid = new Raid(helper.absolutePos(new BlockPos(2, 2, 2)), Difficulty.HARD);
        float[] vanilla = {0.0F, 0.1F, 0.25F, 0.5F, 0.75F};
        for (int level = 1; level <= vanilla.length; level++) {
            raid.setRaidOmenLevel(level);
            check(helper, raid.getEnchantOdds() == vanilla[level - 1], "Vanilla enchant odds changed at omen level " + level);
        }

        raid.setRaidOmenLevel(6);
        check(helper, raid.getEnchantOdds() == 0.8F, "Level VI enchant odds were not monotonic");
        raid.setRaidOmenLevel(1_000);
        check(helper, raid.getEnchantOdds() == 1.0F, "High omen enchant odds did not saturate at 100%");
        raid.setRaidOmenLevel(Integer.MAX_VALUE);
        check(helper, raid.getEnchantOdds() == 1.0F, "Maximum omen enchant odds exceeded their natural endpoint");
        helper.succeed();
    }

    private static void assertEveryBonusCompositionIndexIsSafe(GameTestHelper helper, Raid raid) {
        try {
            Class<?> raiderType = Class.forName("net.minecraft.world.entity.raid.Raid$RaiderType");
            Method method = Raid.class.getDeclaredMethod("getDefaultNumSpawns", raiderType, int.class, boolean.class);
            method.setAccessible(true);
            for (Object type : raiderType.getEnumConstants()) {
                int count = (int) method.invoke(raid, type, Integer.MAX_VALUE, true);
                check(helper, count >= 0, "Final raid composition contained a negative count");
            }
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not verify the private vanilla wave table", exception);
        }
    }

    private static boolean invokeBoolean(Raid raid, String methodName) {
        try {
            Method method = Raid.class.getDeclaredMethod(methodName);
            method.setAccessible(true);
            return (boolean) method.invoke(raid);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not invoke Raid." + methodName, exception);
        }
    }

    private static void setIntField(Raid raid, String fieldName, int value) {
        try {
            Field field = Raid.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.setInt(raid, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not set Raid." + fieldName, exception);
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
