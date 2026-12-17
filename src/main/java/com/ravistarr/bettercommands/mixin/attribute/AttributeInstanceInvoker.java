package com.ravistarr.bettercommands.mixin.attribute;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets a limit change force entities to recompute (and re-sync) cached attribute values. */
@Mixin(AttributeInstance.class)
public interface AttributeInstanceInvoker {
    @Invoker("setDirty")
    void bettercommands$setDirty();
}
