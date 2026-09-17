package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.effect.EffectBehavior;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Redirect(
        method = {
            "onEffectAdded",
            "onEffectUpdated",
            "getDamageAfterMagicAbsorb",
            "getCurrentSwingDuration",
            "getJumpBoostPower",
            "travelInAir"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;getAmplifier()I"
        )
    )
    private int bettereffectcommand$useSafeGameplayAmplifier(MobEffectInstance effect) {
        return EffectBehavior.directAmplifier(effect.getEffect().value(), effect.getAmplifier());
    }
}
