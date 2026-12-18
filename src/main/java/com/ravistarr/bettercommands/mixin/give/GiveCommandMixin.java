package com.ravistarr.bettercommands.mixin.give;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.give.GiveService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.server.commands.GiveCommand;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/** Routes vanilla /give through {@link GiveService}: configurable cap and shulker-box packing. */
@Mixin(GiveCommand.class)
public abstract class GiveCommandMixin {
    @Inject(method = "giveItem", at = @At("HEAD"), cancellable = true)
    private static void bettercommands$give(CommandSourceStack source, ItemInput input, Collection<ServerPlayer> players,
                                            int count, CallbackInfoReturnable<Integer> cir) throws CommandSyntaxException {
        if (BetterCommandsConfig.give().enabled) {
            cir.setReturnValue(GiveService.give(source, input.createItemStack(1), players, count));
        }
    }
}
