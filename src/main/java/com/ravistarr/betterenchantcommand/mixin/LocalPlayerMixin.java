package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @WrapOperation(method = "modifyInput", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double betterenchantcommand$normalizeSneakingInput(LocalPlayer player, Holder<Attribute> attribute, Operation<Double> original) {
        return Math.min(1, original.call(player, attribute));
    }
    @ModifyReturnValue(method = "modifyInput", at = @At("RETURN"))
    private Vec2 betterenchantcommand$extraSneakingSpeed(Vec2 input) {
        var player = (LocalPlayer) (Object) this;
        return player.isMovingSlowly() ? input.scale((float) Math.max(1, player.getAttributeValue(Attributes.SNEAKING_SPEED))) : input;
    }
}
