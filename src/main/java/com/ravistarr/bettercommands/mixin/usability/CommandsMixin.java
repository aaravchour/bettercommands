package com.ravistarr.bettercommands.mixin.usability;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.usability.DidYouMean;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers the command being run, and adds "did you mean" hints after a parse error. */
@Mixin(Commands.class)
abstract class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"))
    private static void bettercommands$rememberCommand(CommandSourceStack source, ParseBox.Result command,
                                                       String commandString, CallbackInfo ci) {
        DidYouMean.CURRENT_COMMAND.set(commandString);
    }

    @Inject(method = "performCommand", at = @At("RETURN"))
    private static void bettercommands$forgetCommand(CommandSourceStack source, ParseBox.Result command,
                                                     String commandString, CallbackInfo ci) {
        DidYouMean.CURRENT_COMMAND.remove();
    }

    @Inject(method = "finishParsing", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/commands/CommandSourceStack;sendFailure(Lnet/minecraft/network/chat/Component;)V",
        ordinal = 1, shift = At.Shift.AFTER))
    private static void bettercommands$didYouMean(ParseBox.Result command, CommandSourceStack sender,
                                                  CallbackInfoReturnable<?> cir,
                                                  @Local CommandSyntaxException error) {
        DidYouMean.afterParseError(sender, command.commandString(), error);
    }
}
