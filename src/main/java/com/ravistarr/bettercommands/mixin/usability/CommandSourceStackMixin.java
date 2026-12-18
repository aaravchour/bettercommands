package com.ravistarr.bettercommands.mixin.usability;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.ravistarr.bettercommands.usability.DidYouMean;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.execution.TraceCallbacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Did you mean" hints for unknown IDs that only turn up while a command runs. */
@Mixin(CommandSourceStack.class)
abstract class CommandSourceStackMixin {
    @Inject(method = "handleError", at = @At("TAIL"))
    private void bettercommands$didYouMean(CommandExceptionType type, Message message, boolean forked,
                                           TraceCallbacks tracer, CallbackInfo ci) {
        if (!forked) {
            DidYouMean.afterError((CommandSourceStack) (Object) this, message);
        }
    }
}
