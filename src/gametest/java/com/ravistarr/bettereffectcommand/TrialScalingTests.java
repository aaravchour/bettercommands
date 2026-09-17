package com.ravistarr.bettereffectcommand;

import com.ravistarr.bettereffectcommand.access.TrialSpawnerChallengeAccess;
import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.EncounterAttributeScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerStateData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

public final class TrialScalingTests {
    @GameTest
    public void badOmenConversionPreservesFullAmplifierAndSaturatesDuration(GameTestHelper helper) {
        Player ordinary = helper.makeMockPlayer(GameType.SURVIVAL);
        ordinary.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 200, 4));
        transformBadOmen(ordinary);
        MobEffectInstance ordinaryTrial = ordinary.getEffect(MobEffects.TRIAL_OMEN);
        check(helper, ordinaryTrial != null, "Bad Omen was not converted to Trial Omen");
        check(helper, ordinaryTrial.getAmplifier() == 4, "Level V Trial Omen lost its amplifier");
        check(helper, ordinaryTrial.getDuration() == 90_000, "Level V Trial Omen duration changed");

        Player maximum = helper.makeMockPlayer(GameType.SURVIVAL);
        maximum.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 200, Integer.MAX_VALUE));
        transformBadOmen(maximum);
        MobEffectInstance maximumTrial = maximum.getEffect(MobEffects.TRIAL_OMEN);
        check(helper, maximumTrial != null, "Maximum Bad Omen was not converted");
        check(helper, maximum.getEffect(MobEffects.BAD_OMEN) == null, "Bad Omen remained after conversion");
        check(helper, maximumTrial.getAmplifier() == Integer.MAX_VALUE, "Maximum Trial Omen amplifier was truncated");
        check(helper, maximumTrial.getDuration() == Integer.MAX_VALUE, "Maximum Trial Omen duration wrapped");
        helper.succeed();
    }

    @GameTest
    public void ominousActivationCapturesHighestNearbyTrialOmen(GameTestHelper helper) {
        Player lower = helper.makeMockPlayer(GameType.SURVIVAL);
        Player higher = helper.makeMockPlayer(GameType.SURVIVAL);
        lower.addEffect(new MobEffectInstance(MobEffects.TRIAL_OMEN, 200, 5));
        higher.addEffect(new MobEffectInstance(MobEffects.TRIAL_OMEN, 200, 1_000));

        PlayerDetector detector = (level, selector, pos, range, lineOfSight) -> List.of(lower.getUUID(), higher.getUUID());
        PlayerDetector.EntitySelector selector = PlayerDetector.EntitySelector.onlySelectPlayers(List.of(lower, higher));
        TrialSpawner spawner = new TrialSpawner(
            TrialSpawner.FullConfig.DEFAULT,
            new TestStateAccessor(),
            detector,
            selector
        );
        BlockPos relativePos = new BlockPos(2, 2, 2);
        BlockPos absolutePos = helper.absolutePos(relativePos);
        helper.setBlock(relativePos, Blocks.TRIAL_SPAWNER);

        spawner.applyOminous(helper.getLevel(), absolutePos);
        TrialSpawnerChallengeAccess access = challengeAccess(spawner);
        check(helper, access.bettereffectcommand$getTrialOmenAmplifier() == 1_000, "Spawner did not capture the highest nearby Trial Omen");
        check(helper, spawner.activeConfig() != spawner.normalConfig(), "High ominous challenge did not select a derived config");

        spawner.removeOminous(helper.getLevel(), absolutePos);
        check(helper, access.bettereffectcommand$getTrialOmenAmplifier() == 0, "Removing ominous state did not reset challenge data");
        helper.succeed();
    }

    @GameTest
    public void derivedSpawnerConfigIsCachedBoundedAndPersisted(GameTestHelper helper) {
        TrialSpawnerConfig normal = TrialSpawnerConfig.builder().build();
        TrialSpawnerConfig ominous = TrialSpawnerConfig.builder()
            .totalMobs(6.0F)
            .simultaneousMobs(2.0F)
            .totalMobsAddedPerPlayer(2.0F)
            .simultaneousMobsAddedPerPlayer(1.0F)
            .ticksBetweenSpawn(40)
            .build();
        TrialSpawner.FullConfig fullConfig = new TrialSpawner.FullConfig(
            Holder.direct(normal),
            Holder.direct(ominous),
            36_000,
            14
        );
        TrialSpawner spawner = newSpawner(fullConfig);
        setBooleanField(spawner, "isOminous", true);
        TrialSpawnerChallengeAccess access = challengeAccess(spawner);

        access.bettereffectcommand$setTrialOmenAmplifier(4);
        check(helper, spawner.activeConfig() == ominous, "Level V did not retain the exact vanilla config object");

        access.bettereffectcommand$setTrialOmenAmplifier(5);
        TrialSpawnerConfig firstHigh = spawner.activeConfig();
        check(helper, firstHigh == spawner.activeConfig(), "Derived high-omen config was not cached");
        check(helper, firstHigh != ominous, "Level VI did not derive a challenge config");
        check(helper, firstHigh.calculateTargetTotalMobs(0) == 7, "Level VI total mobs did not scale by its first tier");
        check(helper, firstHigh.calculateTargetSimultaneousMobs(0) == 3, "Level VI simultaneous cap did not gain one slot");
        check(helper, firstHigh.ticksBetweenSpawn() == 35, "Level VI spawn interval did not scale safely");

        access.bettereffectcommand$setTrialOmenAmplifier(Integer.MAX_VALUE);
        TrialSpawnerConfig maximum = spawner.activeConfig();
        check(helper, maximum != firstHigh, "Challenge change did not invalidate the derived config cache");
        check(helper, maximum.calculateTargetTotalMobs(0) == 18, "Maximum trial mob multiplier exceeded or missed its cap");
        check(helper, maximum.calculateTargetTotalMobs(1) == 24, "Per-player total mob scaling was not capped consistently");
        check(helper, maximum.calculateTargetSimultaneousMobs(0) == 8, "Maximum simultaneous bonus missed its cap");
        check(helper, maximum.ticksBetweenSpawn() == 10, "Maximum spawn cadence missed its fixed floor");
        check(helper, spawner.ominousConfig() == maximum, "Ominous reset path did not share the cached derived config");

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        spawner.store(output);
        CompoundTag saved = output.buildResult();
        check(
            helper,
            saved.getIntOr(TrialSpawnerChallengeAccess.STORAGE_KEY, -1) == Integer.MAX_VALUE,
            "Spawner save data lost the challenge amplifier"
        );

        TrialSpawner loaded = newSpawner(TrialSpawner.FullConfig.DEFAULT);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        check(
            helper,
            challengeAccess(loaded).bettereffectcommand$getTrialOmenAmplifier() == Integer.MAX_VALUE,
            "Spawner load data lost the challenge amplifier"
        );

        CompoundTag legacy = saved.copy();
        legacy.remove(TrialSpawnerChallengeAccess.STORAGE_KEY);
        TrialSpawner missingField = newSpawner(TrialSpawner.FullConfig.DEFAULT);
        missingField.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), legacy));
        check(
            helper,
            challengeAccess(missingField).bettereffectcommand$getTrialOmenAmplifier() == 0,
            "Missing challenge data did not use the backward-compatible default"
        );
        helper.succeed();
    }

    @GameTest
    public void trialCombatModifiersAreFiniteAndIdempotent(GameTestHelper helper) {
        var mob = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.TRIAL_SPAWNER);
        check(helper, mob != null, "Could not create a trial test mob");
        float vanillaHealth = mob.getMaxHealth();
        double vanillaDamage = mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        EncounterAttributeScaling.applyTrial(
            mob,
            EffectScaling.MAX_LEVEL,
            GameplayLimits.RAID_HEALTH_MULTIPLIER,
            GameplayLimits.RAID_DAMAGE_MULTIPLIER
        );
        check(helper, Float.isFinite(mob.getMaxHealth()), "Trial mob health became non-finite");
        check(helper, Double.isFinite(mob.getAttributeValue(Attributes.ATTACK_DAMAGE)), "Trial mob damage became non-finite");
        check(helper, mob.getMaxHealth() == vanillaHealth * 4.0F, "Trial mob health missed its bounded raid-equivalent cap");
        check(helper, mob.getAttributeValue(Attributes.ATTACK_DAMAGE) == vanillaDamage * 3.0, "Trial mob damage missed its cap");
        check(
            helper,
            mob.getAttribute(Attributes.MAX_HEALTH).getModifier(EncounterAttributeScaling.TRIAL_HEALTH_MODIFIER_ID) != null,
            "Stable trial health modifier was missing"
        );

        mob.setHealth(mob.getMaxHealth() / 2.0F);
        EncounterAttributeScaling.applyTrial(
            mob,
            EffectScaling.MAX_LEVEL,
            GameplayLimits.RAID_HEALTH_MULTIPLIER,
            GameplayLimits.RAID_DAMAGE_MULTIPLIER
        );
        check(helper, mob.getHealth() == mob.getMaxHealth() / 2.0F, "Repeated trial scaling healed the mob");
        check(
            helper,
            EffectScaling.rewardRollCount(EffectScaling.MAX_LEVEL, GameplayLimits.EXTRA_REWARD_ROLLS) == 4,
            "Reward work exceeded its cap"
        );
        helper.succeed();
    }

    private static TrialSpawner newSpawner(TrialSpawner.FullConfig config) {
        return new TrialSpawner(
            config,
            new TestStateAccessor(),
            PlayerDetector.NO_CREATIVE_PLAYERS,
            PlayerDetector.EntitySelector.SELECT_FROM_LEVEL
        );
    }

    private static TrialSpawnerChallengeAccess challengeAccess(TrialSpawner spawner) {
        return (TrialSpawnerChallengeAccess) (Object) spawner;
    }

    private static void transformBadOmen(Player player) {
        try {
            Method method = TrialSpawnerStateData.class.getDeclaredMethod("transformBadOmenIntoTrialOmen", Player.class);
            method.setAccessible(true);
            method.invoke(null, player);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not invoke Bad Omen conversion", exception);
        }
    }

    private static void setBooleanField(TrialSpawner spawner, String fieldName, boolean value) {
        try {
            Field field = TrialSpawner.class.getDeclaredField(fieldName);
            field.setAccessible(true);
            field.setBoolean(spawner, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not set TrialSpawner." + fieldName, exception);
        }
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }

    private static final class TestStateAccessor implements TrialSpawner.StateAccessor {
        private TrialSpawnerState state = TrialSpawnerState.INACTIVE;

        @Override
        public void setState(Level level, TrialSpawnerState state) {
            this.state = state;
        }

        @Override
        public TrialSpawnerState getState() {
            return state;
        }

        @Override
        public void markUpdated() {
        }
    }
}
