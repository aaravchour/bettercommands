package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectBehavior;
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
            "getModifiedSwingDuration",
            "getJumpBoostPower",
            "travelInAir"
        },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;getAmplifier()I"
        )
    )
    private int bettercommands$useSafeGameplayAmplifier(MobEffectInstance effect) {
        return EffectBehavior.directAmplifier(effect.getEffect().value(), effect.getAmplifier());
    }
}
