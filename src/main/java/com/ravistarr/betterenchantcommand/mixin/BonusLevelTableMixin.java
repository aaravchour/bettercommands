package com.ravistarr.betterenchantcommand.mixin;

import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BonusLevelTableCondition.class)
public abstract class BonusLevelTableMixin {
    @Inject(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z", at = @At("HEAD"), cancellable = true)
    private void betterenchantcommand$extendChanceTable(LootContext context, CallbackInfoReturnable<Boolean> cir) {
        var condition = (BonusLevelTableCondition) (Object) this;
        var values = condition.values();
        ItemInstance tool = context.getOptionalParameter(LootContextParams.TOOL);
        int level = tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(condition.enchantment(), tool);
        if (values.size() >= 2 && level >= values.size()) {
            float last = values.getLast();
            double step = last - values.get(values.size() - 2);
            double chance = Math.clamp(last + step * ((long) level - values.size() + 1), 0, 1);
            cir.setReturnValue(context.getRandom().nextFloat() < chance);
        }
    }
}
