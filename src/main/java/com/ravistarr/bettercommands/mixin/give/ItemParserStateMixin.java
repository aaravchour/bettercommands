package com.ravistarr.bettercommands.mixin.give;

import com.mojang.brigadier.StringReader;
import com.ravistarr.bettercommands.give.ComponentValueSuggestions;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.RegistryOps;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suggests values inside {@code item[component=...]}, where vanilla suggests nothing. */
@Mixin(targets = "net.minecraft.commands.arguments.item.ItemParser$State")
public abstract class ItemParserStateMixin {
    @Shadow @Final private StringReader reader;
    @Shadow @Final private ItemParser.Visitor visitor;

    @Inject(method = "readComponent", at = @At("HEAD"))
    private void bettercommands$suggestValues(TagParser<?> tagParser, RegistryOps<?> registryOps,
                                              DataComponentType<?> type, CallbackInfo ci) {
        ComponentValueSuggestions.forComponent(type, this.reader.getCursor())
            .ifPresent(this.visitor::visitSuggestions);
    }
}
