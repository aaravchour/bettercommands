package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @WrapOperation(method = "travelInWater", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double betterenchantcommand$boundedWaterInterpolation(LivingEntity entity, Holder<Attribute> attribute, Operation<Double> original) {
        return Math.min(1, original.call(entity, attribute));
    }

    @WrapOperation(method = "travelInWater", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"))
    private void betterenchantcommand$extraSwimmingSpeed(LivingEntity entity, float speed, Vec3 input, Operation<Void> original) {
        double efficiency = entity.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
        // Keep drag stable; excess Depth Strider increases propulsion instead.
        original.call(entity, (float) Math.min(Float.MAX_VALUE, speed * Math.max(1, efficiency)), input);
    }
}
