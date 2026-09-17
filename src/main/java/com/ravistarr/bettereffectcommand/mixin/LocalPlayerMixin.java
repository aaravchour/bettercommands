package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.effect.EffectBehavior;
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
    private int bettereffectcommand$capAutoJumpHeight(MobEffectInstance effect) {
        return EffectBehavior.directAmplifier(effect.getEffect().value(), effect.getAmplifier());
    }
}
