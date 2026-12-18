package com.ravistarr.bettercommands.mixin.give;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.ravistarr.bettercommands.give.LegacyItemNbt;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * Accepts the old NBT item syntax, {@code item{...}}, anywhere an item is typed (such as /give and
 * /item). The NBT is upgraded to components with {@link LegacyItemNbt}.
 */
@Mixin(ItemParser.class)
public abstract class ItemParserMixin {
    @Unique
    private static final DynamicCommandExceptionType BETTERCOMMANDS$BAD_LEGACY_NBT = new DynamicCommandExceptionType(
        message -> Component.literal("Couldn't convert old item NBT: " + message));

    @Shadow @Final private HolderGetter<Item> items;
    @Shadow @Final private RegistryOps<Tag> registryOps;

    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;Lnet/minecraft/commands/arguments/item/ItemParser$Visitor;)V",
        at = @At("HEAD"), cancellable = true)
    private void bettercommands$parseLegacyNbt(StringReader reader, ItemParser.Visitor visitor, CallbackInfo ci)
        throws CommandSyntaxException {
        int start = reader.getCursor();
        Optional<? extends Holder<Item>> item;
        try {
            Identifier id = Identifier.read(reader);
            item = reader.canRead() && reader.peek() == '{'
                ? this.items.get(ResourceKey.create(Registries.ITEM, id))
                : Optional.empty();
        } catch (CommandSyntaxException notAnItem) {
            item = Optional.empty();
        }
        if (item.isEmpty()) {
            // Not the old syntax: let vanilla parse it, and report any error, from the start.
            reader.setCursor(start);
            return;
        }

        int nbtStart = reader.getCursor();
        try {
            CompoundTag tag = TagParser.parseCompoundAsArgument(reader);
            DataComponentPatch patch = LegacyItemNbt.toComponents(item.get(), tag, this.registryOps)
                .getOrThrow(message -> {
                    reader.setCursor(nbtStart);
                    return BETTERCOMMANDS$BAD_LEGACY_NBT.createWithContext(reader, message);
                });
            visitor.visitItem(item.get());
            DataComponentPatch.SplitResult split = patch.split();
            for (TypedDataComponent<?> component : split.added()) {
                bettercommands$visit(visitor, component);
            }
            for (DataComponentType<?> removed : split.removed()) {
                visitor.visitRemovedComponent(removed);
            }
        } catch (CommandSyntaxException e) {
            if (reader.getCursor() == start) {
                reader.setCursor(nbtStart);
            }
            throw e;
        }
        ci.cancel();
    }

    @Unique
    private static <T> void bettercommands$visit(ItemParser.Visitor visitor, TypedDataComponent<T> component) {
        visitor.visitComponent(component.type(), component.value());
    }
}
