package com.ravistarr.betterenchantcommand.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownTrident.class)
public abstract class ThrownTridentMixin {
    @ModifyVariable(method = "tick", at = @At("STORE"), ordinal = 0)
    private int betterenchantcommand$fullLoyalty(int marker) {
        var trident = (ThrownTrident) (Object) this;
        return trident.level() instanceof ServerLevel server
                ? EnchantmentHelper.getTridentReturnToOwnerAcceleration(server, trident.getPickupItemStackOrigin(), trident) : marker;
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/arrow/ThrownTrident;setPosRaw(DDD)V"))
    private void betterenchantcommand$avoidVerticalOvershoot(ThrownTrident trident, double x, double y, double z, Operation<Void> original) {
        Entity owner = trident.getOwner();
        if (owner != null) y = Math.clamp(y, Math.min(trident.getY(), owner.getEyeY()), Math.max(trident.getY(), owner.getEyeY()));
        original.call(trident, x, y, z);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;tick()V"))
    private void betterenchantcommand$avoidReturnOvershoot(CallbackInfo ci) {
        var trident = (ThrownTrident) (Object) this;
        Entity owner = trident.getOwner();
        if (trident.level() instanceof ServerLevel && trident.isNoPhysics() && owner != null) {
            Vec3 remaining = owner.getEyePosition().subtract(trident.position());
            if (trident.getDeltaMovement().lengthSqr() > remaining.lengthSqr()) trident.setDeltaMovement(remaining);
        }
    }
}
