package com.ravistarr.bettercommands.mixin.usability;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrTagArgument;
import net.minecraft.server.commands.EffectCommands;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Collection;

@Mixin(EffectCommands.class)
public interface EffectCommandsInvoker {
    @Invoker("giveEffect")
    static int bettercommands$giveEffect(CommandSourceStack source, Collection<? extends Entity> entities,
                                         ResourceOrTagArgument.Result<MobEffect> effect, @Nullable Integer seconds,
                                         int amplifier, boolean particles) {
        throw new AssertionError();
    }

    @Invoker("getMobEffect")
    static ResourceOrTagArgument.Result<MobEffect> bettercommands$getMobEffect(
        com.mojang.brigadier.context.CommandContext<CommandSourceStack> context, String name) {
        throw new AssertionError();
    }
}
