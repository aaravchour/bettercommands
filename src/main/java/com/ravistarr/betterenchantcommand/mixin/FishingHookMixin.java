package com.ravistarr.betterenchantcommand.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.core.BlockPos;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @Shadow private int timeUntilLured;

    // A negative wait causes vanilla to reroll forever instead of progressing to a bite.
    @Inject(method = "catchingFish", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/entity/projectile/FishingHook;timeUntilLured:I",
            opcode = org.objectweb.asm.Opcodes.PUTFIELD, ordinal = 3, shift = At.Shift.AFTER))
    private void betterenchantcommand$positiveWait(BlockPos pos, CallbackInfo ci) {
        timeUntilLured = Math.max(1, timeUntilLured);
    }
}
