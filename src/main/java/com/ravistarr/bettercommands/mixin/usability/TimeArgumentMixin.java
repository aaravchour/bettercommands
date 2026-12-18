package com.ravistarr.bettercommands.mixin.usability;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.usability.Durations;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.advancements.predicates.MinMaxBounds.Bounds;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets every time argument (/weather, /time, /schedule, ...) take minutes, hours and mixed units,
 * like {@code 5m} or {@code 1h30m}. Plain vanilla forms ({@code 30s}, {@code 2d}, {@code 100}) are
 * left to vanilla.
 */
@Mixin(TimeArgument.class)
abstract class TimeArgumentMixin {
    @Shadow
    @Final
    private Bounds<Integer> bounds;

    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;)Ljava/lang/Integer;", at = @At("HEAD"),
        cancellable = true)
    private void bettercommands$moreUnits(StringReader reader, CallbackInfoReturnable<Integer> cir)
        throws CommandSyntaxException {
        Integer ticks = Durations.readExtended(reader, bounds.min().orElse(Integer.MIN_VALUE),
            bounds.max().orElse(Integer.MAX_VALUE));
        if (ticks != null) {
            cir.setReturnValue(ticks);
        }
    }
}
