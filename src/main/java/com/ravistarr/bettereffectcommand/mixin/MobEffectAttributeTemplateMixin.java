package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.util.EffectScaling;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.effect.MobEffect$AttributeTemplate")
public abstract class MobEffectAttributeTemplateMixin {
    @Shadow @Final private Identifier id;
    @Shadow @Final private double amount;
    @Shadow @Final private AttributeModifier.Operation operation;

    @Inject(method = "create", at = @At("HEAD"), cancellable = true)
    private void bettereffectcommand$avoidAttributeLevelOverflow(
        int amplifier,
        CallbackInfoReturnable<AttributeModifier> callback
    ) {
        callback.setReturnValue(new AttributeModifier(
            this.id,
            EffectScaling.linearAmount(this.amount, amplifier),
            this.operation
        ));
    }
}
