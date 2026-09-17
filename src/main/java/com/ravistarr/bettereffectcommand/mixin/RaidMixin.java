package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.EncounterAttributeScaling;
import com.ravistarr.bettereffectcommand.util.GameplayLimits;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Raid.class)
public abstract class RaidMixin {
    @Shadow private int raidOmenLevel;
    @Shadow private int groupsSpawned;
    @Shadow private int raidCooldownTicks;
    @Shadow @Final private int numGroups;

    @Shadow public abstract int getTotalRaidersAlive();

    @Inject(method = "getMaxRaidOmenLevel", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$allowFullRaidOmen(CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(Integer.MAX_VALUE);
    }

    @Inject(method = "absorbRaidOmen", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$accumulateRaidOmenSafely(
        ServerPlayer player,
        CallbackInfoReturnable<Boolean> callback
    ) {
        MobEffectInstance effect = player.getEffect(MobEffects.RAID_OMEN);
        if (effect == null) {
            callback.setReturnValue(false);
            return;
        }

        this.raidOmenLevel = EffectScaling.saturatingAddLevel(this.raidOmenLevel, effect.getAmplifier());
        if (!((Raid) (Object) this).hasFirstWaveSpawned()) {
            player.awardStat(Stats.RAID_TRIGGER);
            CriteriaTriggers.RAID_OMEN.trigger(player);
        }
        callback.setReturnValue(true);
    }

    @Inject(method = "hasMoreWaves", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$includeCappedExtraWaves(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(this.groupsSpawned < bettereffectcommand$totalWaves());
    }

    @Inject(method = "shouldSpawnBonusGroup", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$reuseFinalCompositionForExtraWaves(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(
            this.groupsSpawned >= this.numGroups
                && this.groupsSpawned < bettereffectcommand$totalWaves()
                && this.getTotalRaidersAlive() == 0
        );
    }

    @Inject(method = "shouldSpawnGroup", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$spawnEveryBoundedWave(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(
            this.raidCooldownTicks == 0
                && this.groupsSpawned < bettereffectcommand$totalWaves()
                && this.getTotalRaidersAlive() == 0
        );
    }

    @ModifyVariable(method = "spawnGroup", at = @At(value = "STORE"), index = 11)
    private int bettereffectcommand$scaleWavePopulation(int vanillaCount) {
        return EffectScaling.raidSpawnCount(
            vanillaCount,
            this.raidOmenLevel,
            GameplayLimits.RAID_MOB_MULTIPLIER
        );
    }

    @Inject(method = "joinRaid", at = @At("HEAD"))
    private void bettereffectcommand$scaleRaiderBeforeHealthAccounting(
        ServerLevel level,
        int groupNumber,
        Raider raider,
        @Nullable BlockPos pos,
        boolean exists,
        CallbackInfo callback
    ) {
        EncounterAttributeScaling.applyRaid(
            raider,
            this.raidOmenLevel,
            GameplayLimits.RAID_HEALTH_MULTIPLIER,
            GameplayLimits.RAID_DAMAGE_MULTIPLIER
        );
    }

    @Inject(method = "getEnchantOdds", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$extendEnchantOdds(CallbackInfoReturnable<Float> callback) {
        if (this.raidOmenLevel > 5) {
            callback.setReturnValue(EffectScaling.raidEnchantOdds(this.raidOmenLevel));
        }
    }

    @ModifyArg(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;<init>(Lnet/minecraft/core/Holder;IIZZZ)V"
        ),
        index = 2
    )
    private int bettereffectcommand$capHeroReward(int vanillaAmplifier) {
        if (this.raidOmenLevel <= 5) {
            return vanillaAmplifier;
        }
        return EffectScaling.heroRewardAmplifier(
            this.raidOmenLevel,
            GameplayLimits.HERO_OF_THE_VILLAGE_LEVEL
        );
    }

    private int bettereffectcommand$totalWaves() {
        return EffectScaling.raidTotalWaves(
            this.numGroups,
            this.raidOmenLevel,
            GameplayLimits.RAID_EXTRA_WAVES
        );
    }
}
