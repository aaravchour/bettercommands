package com.ravistarr.bettercommands.mixin.usability;

import com.ravistarr.bettercommands.usability.ClickableResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Supplier;

/** Lets some command results be clicked to copy them. */
@Mixin(CommandSourceStack.class)
abstract class CommandSourceStackSuccessMixin {
    @ModifyVariable(method = "sendSuccess", at = @At("HEAD"), argsOnly = true)
    private Supplier<Component> bettercommands$clickable(Supplier<Component> message) {
        return () -> ClickableResults.decorate(message.get());
    }
}
