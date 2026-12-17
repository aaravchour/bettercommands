package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectBehavior;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Redirect(
        method = "updateAutoJump",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;getAmplifier()I"
        )
    )
    private int bettercommands$capAutoJumpHeight(MobEffectInstance effect) {
        return EffectBehavior.directAmplifier(effect.getEffect().value(), effect.getAmplifier());
    }
}
