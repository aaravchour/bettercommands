package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerStateData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TrialSpawnerStateData.class)
public abstract class TrialSpawnerStateDataMixin {
    private static final int TRIAL_OMEN_TICKS_PER_LEVEL = 18_000;

    @Inject(method = "transformBadOmenIntoTrialOmen", at = @At("HEAD"), cancellable = true)
    private static void bettereffectcommand$preserveBadOmenChallenge(Player player, CallbackInfo callback) {
        MobEffectInstance badOmen = player.getEffect(MobEffects.BAD_OMEN);
        if (badOmen == null) {
            callback.cancel();
            return;
        }

        int amplifier = badOmen.getAmplifier();
        int duration = EffectScaling.durationForAmplifier(TRIAL_OMEN_TICKS_PER_LEVEL, amplifier);
        player.removeEffect(MobEffects.BAD_OMEN);
        player.addEffect(new MobEffectInstance(MobEffects.TRIAL_OMEN, duration, amplifier));
        callback.cancel();
    }
}
