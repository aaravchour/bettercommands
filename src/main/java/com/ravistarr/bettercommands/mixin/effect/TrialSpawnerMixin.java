package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.access.TrialSpawnerChallengeAccess;
import com.ravistarr.bettercommands.effect.EffectScaling;
import com.ravistarr.bettercommands.effect.EncounterAttributeScaling;
import com.ravistarr.bettercommands.effect.GameplayLimits;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Mixin(TrialSpawner.class)
public abstract class TrialSpawnerMixin implements TrialSpawnerChallengeAccess {
    @Shadow private boolean isOminous;

    @Unique private int bettercommands$trialOmenAmplifier;
    @Unique private int bettercommands$cachedAmplifier = -1;
    @Unique private @Nullable TrialSpawnerConfig bettercommands$cachedBaseConfig;
    @Unique private @Nullable TrialSpawnerConfig bettercommands$cachedDerivedConfig;

    @Override
    public int bettercommands$getTrialOmenAmplifier() {
        return this.bettercommands$trialOmenAmplifier;
    }

    @Override
    public void bettercommands$setTrialOmenAmplifier(int amplifier) {
        int safeAmplifier = Math.max(amplifier, 0);
        if (this.bettercommands$trialOmenAmplifier != safeAmplifier) {
            this.bettercommands$trialOmenAmplifier = safeAmplifier;
            bettercommands$invalidateDerivedConfig();
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void bettercommands$loadChallenge(ValueInput input, CallbackInfo callback) {
        bettercommands$setTrialOmenAmplifier(input.getIntOr(STORAGE_KEY, 0));
    }

    @Inject(method = "store", at = @At("TAIL"))
    private void bettercommands$storeChallenge(ValueOutput output, CallbackInfo callback) {
        output.putInt(STORAGE_KEY, this.bettercommands$trialOmenAmplifier);
    }

    @Inject(method = "applyOminous", at = @At("HEAD"))
    private void bettercommands$captureHighestTrialOmen(
        ServerLevel level,
        BlockPos spawnerPos,
        CallbackInfo callback
    ) {
        TrialSpawner self = (TrialSpawner) (Object) this;
        List<UUID> detected = self.getPlayerDetector().detect(
            level,
            self.getEntitySelector(),
            spawnerPos,
            self.getRequiredPlayerRange(),
            true
        );
        Set<UUID> detectedIds = new HashSet<>(detected);
        int highestAmplifier = self.getEntitySelector()
            .getPlayers(level, player -> detectedIds.contains(player.getUUID()))
            .stream()
            .map(player -> player.getEffect(MobEffects.TRIAL_OMEN))
            .filter(effect -> effect != null)
            .mapToInt(MobEffectInstance::getAmplifier)
            .max()
            .orElse(0);
        bettercommands$setTrialOmenAmplifier(highestAmplifier);
    }

    @Inject(method = "removeOminous", at = @At("TAIL"))
    private void bettercommands$resetChallenge(ServerLevel level, BlockPos spawnerPos, CallbackInfo callback) {
        bettercommands$setTrialOmenAmplifier(0);
    }

    @Inject(method = "activeConfig", at = @At("RETURN"), cancellable = true)
    private void bettercommands$deriveActiveConfig(CallbackInfoReturnable<TrialSpawnerConfig> callback) {
        if (this.isOminous) {
            callback.setReturnValue(bettercommands$deriveConfig(callback.getReturnValue()));
        }
    }

    @Inject(method = "ominousConfig", at = @At("RETURN"), cancellable = true)
    private void bettercommands$deriveOminousConfig(CallbackInfoReturnable<TrialSpawnerConfig> callback) {
        if (this.isOminous) {
            callback.setReturnValue(bettercommands$deriveConfig(callback.getReturnValue()));
        }
    }

    @Redirect(
        method = "spawnMob",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"
        )
    )
    private boolean bettercommands$spawnWithChallengeStats(ServerLevel level, Entity entity) {
        long omenLevel = EffectScaling.levelFromAmplifier(this.bettercommands$trialOmenAmplifier);
        if (this.isOminous && omenLevel > 5L) {
            entity.getSelfAndPassengers()
                .filter(LivingEntity.class::isInstance)
                .map(LivingEntity.class::cast)
                .forEach(
                    living -> EncounterAttributeScaling.applyTrial(
                        living,
                        omenLevel,
                        GameplayLimits.RAID_HEALTH_MULTIPLIER,
                        GameplayLimits.RAID_DAMAGE_MULTIPLIER
                    )
                );
        }
        return level.tryAddFreshEntityWithPassengers(entity);
    }

    @Redirect(
        method = "ejectReward",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"
        )
    )
    private ObjectArrayList<ItemStack> bettercommands$rollCappedExtraRewards(
        LootTable lootTable,
        LootParams params
    ) {
        ObjectArrayList<ItemStack> result = lootTable.getRandomItems(params);
        if (!this.isOminous) {
            return result;
        }

        long omenLevel = EffectScaling.levelFromAmplifier(this.bettercommands$trialOmenAmplifier);
        int totalRolls = EffectScaling.rewardRollCount(
            omenLevel,
            GameplayLimits.EXTRA_REWARD_ROLLS
        );
        for (int roll = 1; roll < totalRolls; roll++) {
            result.addAll(lootTable.getRandomItems(params));
        }
        return result;
    }

    @Unique
    private TrialSpawnerConfig bettercommands$deriveConfig(TrialSpawnerConfig base) {
        long omenLevel = EffectScaling.levelFromAmplifier(this.bettercommands$trialOmenAmplifier);
        if (omenLevel <= 5L) {
            return base;
        }
        if (
            base == this.bettercommands$cachedBaseConfig
                && this.bettercommands$trialOmenAmplifier == this.bettercommands$cachedAmplifier
                && this.bettercommands$cachedDerivedConfig != null
        ) {
            return this.bettercommands$cachedDerivedConfig;
        }

        double mobMultiplier = EffectScaling.trialMobMultiplier(
            omenLevel,
            GameplayLimits.TRIAL_MOB_MULTIPLIER
        );
        int simultaneousBonus = EffectScaling.trialSimultaneousBonus(
            omenLevel,
            GameplayLimits.TRIAL_SIMULTANEOUS_BONUS
        );
        TrialSpawnerConfig derived = new TrialSpawnerConfig(
            base.spawnRange(),
            EffectScaling.scaledFiniteFloat(base.totalMobs(), mobMultiplier),
            EffectScaling.addToFiniteFloat(base.simultaneousMobs(), simultaneousBonus),
            EffectScaling.scaledFiniteFloat(base.totalMobsAddedPerPlayer(), mobMultiplier),
            base.simultaneousMobsAddedPerPlayer(),
            EffectScaling.trialSpawnInterval(
                base.ticksBetweenSpawn(),
                omenLevel,
                GameplayLimits.TRIAL_SPAWN_INTERVAL_TICKS
            ),
            base.spawnPotentialsDefinition(),
            base.lootTablesToEject(),
            base.itemsToDropWhenOminous()
        );
        this.bettercommands$cachedBaseConfig = base;
        this.bettercommands$cachedAmplifier = this.bettercommands$trialOmenAmplifier;
        this.bettercommands$cachedDerivedConfig = derived;
        return derived;
    }

    @Unique
    private void bettercommands$invalidateDerivedConfig() {
        this.bettercommands$cachedAmplifier = -1;
        this.bettercommands$cachedBaseConfig = null;
        this.bettercommands$cachedDerivedConfig = null;
    }
}
