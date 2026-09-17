package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.access.TrialSpawnerChallengeAccess;
import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.EncounterAttributeScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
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

    @Unique private int bettereffectcommand$trialOmenAmplifier;
    @Unique private int bettereffectcommand$cachedAmplifier = -1;
    @Unique private @Nullable TrialSpawnerConfig bettereffectcommand$cachedBaseConfig;
    @Unique private @Nullable TrialSpawnerConfig bettereffectcommand$cachedDerivedConfig;

    @Override
    public int bettereffectcommand$getTrialOmenAmplifier() {
        return this.bettereffectcommand$trialOmenAmplifier;
    }

    @Override
    public void bettereffectcommand$setTrialOmenAmplifier(int amplifier) {
        int safeAmplifier = Math.max(amplifier, 0);
        if (this.bettereffectcommand$trialOmenAmplifier != safeAmplifier) {
            this.bettereffectcommand$trialOmenAmplifier = safeAmplifier;
            bettereffectcommand$invalidateDerivedConfig();
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void bettereffectcommand$loadChallenge(ValueInput input, CallbackInfo callback) {
        bettereffectcommand$setTrialOmenAmplifier(input.getIntOr(STORAGE_KEY, 0));
    }

    @Inject(method = "store", at = @At("TAIL"))
    private void bettereffectcommand$storeChallenge(ValueOutput output, CallbackInfo callback) {
        output.putInt(STORAGE_KEY, this.bettereffectcommand$trialOmenAmplifier);
    }

    @Inject(method = "applyOminous", at = @At("HEAD"))
    private void bettereffectcommand$captureHighestTrialOmen(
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
        bettereffectcommand$setTrialOmenAmplifier(highestAmplifier);
    }

    @Inject(method = "removeOminous", at = @At("TAIL"))
    private void bettereffectcommand$resetChallenge(ServerLevel level, BlockPos spawnerPos, CallbackInfo callback) {
        bettereffectcommand$setTrialOmenAmplifier(0);
    }

    @Inject(method = "activeConfig", at = @At("RETURN"), cancellable = true)
    private void bettereffectcommand$deriveActiveConfig(CallbackInfoReturnable<TrialSpawnerConfig> callback) {
        if (this.isOminous) {
            callback.setReturnValue(bettereffectcommand$deriveConfig(callback.getReturnValue()));
        }
    }

    @Inject(method = "ominousConfig", at = @At("RETURN"), cancellable = true)
    private void bettereffectcommand$deriveOminousConfig(CallbackInfoReturnable<TrialSpawnerConfig> callback) {
        if (this.isOminous) {
            callback.setReturnValue(bettereffectcommand$deriveConfig(callback.getReturnValue()));
        }
    }

    @Redirect(
        method = "spawnMob",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"
        )
    )
    private boolean bettereffectcommand$spawnWithChallengeStats(ServerLevel level, Entity entity) {
        long omenLevel = EffectScaling.levelFromAmplifier(this.bettereffectcommand$trialOmenAmplifier);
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
    private ObjectArrayList<ItemStack> bettereffectcommand$rollCappedExtraRewards(
        LootTable lootTable,
        LootParams params
    ) {
        ObjectArrayList<ItemStack> result = lootTable.getRandomItems(params);
        if (!this.isOminous) {
            return result;
        }

        long omenLevel = EffectScaling.levelFromAmplifier(this.bettereffectcommand$trialOmenAmplifier);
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
    private TrialSpawnerConfig bettereffectcommand$deriveConfig(TrialSpawnerConfig base) {
        long omenLevel = EffectScaling.levelFromAmplifier(this.bettereffectcommand$trialOmenAmplifier);
        if (omenLevel <= 5L) {
            return base;
        }
        if (
            base == this.bettereffectcommand$cachedBaseConfig
                && this.bettereffectcommand$trialOmenAmplifier == this.bettereffectcommand$cachedAmplifier
                && this.bettereffectcommand$cachedDerivedConfig != null
        ) {
            return this.bettereffectcommand$cachedDerivedConfig;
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
        this.bettereffectcommand$cachedBaseConfig = base;
        this.bettereffectcommand$cachedAmplifier = this.bettereffectcommand$trialOmenAmplifier;
        this.bettereffectcommand$cachedDerivedConfig = derived;
        return derived;
    }

    @Unique
    private void bettereffectcommand$invalidateDerivedConfig() {
        this.bettereffectcommand$cachedAmplifier = -1;
        this.bettereffectcommand$cachedBaseConfig = null;
        this.bettereffectcommand$cachedDerivedConfig = null;
    }
}
