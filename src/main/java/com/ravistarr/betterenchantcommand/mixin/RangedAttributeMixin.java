package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ravistarr.betterenchantcommand.util.EnchantmentAttributeIds;
import net.minecraft.world.entity.ai.attributes.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import java.util.Set;

/** Extend numeric attributes only when an enchantment is actually contributing. */
@Mixin(AttributeInstance.class)
public abstract class RangedAttributeMixin {
    @Shadow public abstract Set<AttributeModifier> getModifiers();

    @WrapOperation(method = "calculateValue", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;sanitizeValue(D)D"))
    private double betterenchantcommand$enchantmentRange(Attribute attribute, double value, Operation<Double> original) {
        if (!(attribute instanceof RangedAttribute ranged) || !Double.isFinite(value)
                || getModifiers().stream().noneMatch(m -> m.amount() > 0 && EnchantmentAttributeIds.contains(m.id()))) {
            return original.call(attribute, value);
        }
        // Resistances, probabilities and unrelated entity dimensions retain their contracts.
        boolean numeric = attribute == Attributes.MINING_EFFICIENCY.value()
                || attribute == Attributes.SUBMERGED_MINING_SPEED.value()
                || attribute == Attributes.OXYGEN_BONUS.value()
                || attribute == Attributes.MOVEMENT_SPEED.value()
                || attribute == Attributes.SNEAKING_SPEED.value()
                || attribute == Attributes.WATER_MOVEMENT_EFFICIENCY.value();
        var config = com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig.get();
        numeric |= config.additionalNumericAttributes != null && config.additionalNumericAttributes.contains(
                net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.getKey(attribute).toString());
        if (!numeric) return original.call(attribute, value);
        double max = attribute == Attributes.SNEAKING_SPEED.value() || attribute == Attributes.WATER_MOVEMENT_EFFICIENCY.value() || attribute == Attributes.MOVEMENT_SPEED.value()
                ? com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig.get().movementLimit() : Float.MAX_VALUE;
        return Math.clamp(value, ranged.getMinValue(), max);
    }
}
