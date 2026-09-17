package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.effect.EffectBehavior;
import com.ravistarr.bettereffectcommand.util.EffectScaling;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public abstract class MobEffectInstanceMixin {
    @Shadow @Final private Holder<MobEffect> effect;
    @Shadow private int amplifier;
    @Shadow private boolean visible;
    @Shadow private boolean showIcon;

    @ModifyArg(
        method = "<init>(Lnet/minecraft/core/Holder;IIZZZLnet/minecraft/world/effect/MobEffectInstance;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(III)I"),
        index = 2
    )
    private int bettereffectcommand$removeConstructorAmplifierLimit(int originalMaximum) {
        return Integer.MAX_VALUE;
    }

    @Redirect(
        method = {"tickServer", "onEffectStarted", "onMobRemoved", "onMobHurt", "onEffectAdded"},
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/effect/MobEffectInstance;amplifier:I"
        )
    )
    private int bettereffectcommand$useSafeCallbackAmplifier(MobEffectInstance instance) {
        return EffectBehavior.callbackAmplifier(this.effect.value(), this.amplifier);
    }

    @Inject(method = "toString", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$avoidDisplayedLevelOverflow(CallbackInfoReturnable<String> callback) {
        MobEffectInstance self = (MobEffectInstance) (Object) this;
        StringBuilder result = new StringBuilder(self.getDescriptionId());
        if (this.amplifier > 0) {
            result.append(" x ").append(EffectScaling.levelFromAmplifier(this.amplifier));
        }
        result.append(", Duration: ")
            .append(self.isInfiniteDuration() ? "infinite" : Integer.toString(self.getDuration()));
        if (!this.visible) {
            result.append(", Particles: false");
        }
        if (!this.showIcon) {
            result.append(", Show Icon: false");
        }
        callback.setReturnValue(result.toString());
    }
}
