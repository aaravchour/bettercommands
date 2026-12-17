package com.ravistarr.bettercommands.mixin.effect;

import com.ravistarr.bettercommands.effect.EffectText;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
    @Inject(method = "getEffectName", at = @At("HEAD"), cancellable = true)
    private void bettercommands$formatEveryAmplifier(
        MobEffectInstance effect,
        CallbackInfoReturnable<Component> callback
    ) {
        callback.setReturnValue(EffectText.withAmplifier(effect.getEffect().value().getDisplayName(), effect.getAmplifier()));
    }
}
