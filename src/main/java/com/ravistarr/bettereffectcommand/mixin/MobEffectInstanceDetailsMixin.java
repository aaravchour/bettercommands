package com.ravistarr.bettereffectcommand.mixin;

import com.mojang.serialization.Codec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.world.effect.MobEffectInstance$Details")
public abstract class MobEffectInstanceDetailsMixin {
    @Redirect(
        method = "lambda$static$1",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/util/ExtraCodecs;UNSIGNED_BYTE:Lcom/mojang/serialization/Codec;"
        )
    )
    private static Codec<Integer> bettereffectcommand$useFullWidthAmplifierCodec() {
        return Codec.intRange(0, Integer.MAX_VALUE);
    }
}
