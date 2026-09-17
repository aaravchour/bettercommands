package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.ravistarr.betterenchantcommand.util.EnchantmentAttributeIds;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentAttributeEffect.class)
public abstract class EnchantmentAttributeEffectMixin {
    @org.spongepowered.asm.mixin.injection.Inject(method = "<init>", at = @At("RETURN"))
    private void betterenchantcommand$registerSyncedIds(net.minecraft.resources.Identifier id,
            net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
            net.minecraft.world.item.enchantment.LevelBasedValue amount, AttributeModifier.Operation operation,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        for (var slot : net.minecraft.world.entity.EquipmentSlot.VALUES) {
            EnchantmentAttributeIds.register(id.withSuffix("/" + slot.getSerializedName()));
        }
    }

    @ModifyReturnValue(method = "getModifier", at = @At("RETURN"))
    private AttributeModifier betterenchantcommand$registerEffect(AttributeModifier modifier) {
        EnchantmentAttributeIds.register(modifier.id());
        return modifier;
    }
}
