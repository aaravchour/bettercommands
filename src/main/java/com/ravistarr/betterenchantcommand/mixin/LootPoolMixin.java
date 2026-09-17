package com.ravistarr.betterenchantcommand.mixin;

import com.ravistarr.betterenchantcommand.util.EnchantedLootMath;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mixin(LootPool.class)
public abstract class LootPoolMixin {
    @Shadow @Final private List<LootPoolEntryContainer> entries;

    @Inject(method = "addRandomItem", at = @At("HEAD"), cancellable = true)
    private void betterenchantcommand$largeLuckWeights(Consumer<ItemStack> result, LootContext context, CallbackInfo ci) {
        if (context.getLuck() <= 10000) return;
        List<LootPoolEntry> valid = new ArrayList<>();
        for (var entry : entries) entry.expand(context, e -> { if (e.getWeight(context.getLuck()) > 0) valid.add(e); });
        long total = 0;
        for (var entry : valid) total += entry.getWeight(context.getLuck());
        if (total > 0) {
            long selected = EnchantedLootMath.nextLong(context.getRandom(), total);
            for (var entry : valid) {
                selected -= entry.getWeight(context.getLuck());
                if (selected < 0) { entry.createItemStack(result, context); break; }
            }
        }
        ci.cancel();
    }
}
