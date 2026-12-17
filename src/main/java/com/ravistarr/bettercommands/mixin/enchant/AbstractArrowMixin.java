package com.ravistarr.bettercommands.mixin.enchant;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    @Unique private int bettercommands$piercing;
    @Shadow public abstract byte getPierceLevel();
    @Shadow public abstract ItemStack getWeaponItem();

    @ModifyExpressionValue(method = "<init>(Lnet/minecraft/world/entity/EntityType;DDDLnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getPiercingCount(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)I"))
    private int bettercommands$storeFullPiercing(int count) {
        bettercommands$piercing = count;
        return Math.min(127, count);
    }

    // Keep the byte getter's ABI. Extend only the collision-count comparison's +1.
    @ModifyConstant(method = "onHitEntity", constant = @Constant(intValue = 1, ordinal = 0))
    private int bettercommands$fullPiercingThreshold(int one) {
        return bettercommands$piercing > 127
                ? (int) Math.min(Integer.MAX_VALUE - 127L, (long) bettercommands$piercing - 126) : one;
    }

    @Inject(method = "setPierceLevel", at = @At("HEAD"))
    private void bettercommands$resetPiercing(byte level, CallbackInfo ci) {
        if (level == 0) bettercommands$piercing = 0;
    }
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void bettercommands$savePiercing(ValueOutput output, CallbackInfo ci) {
        output.putInt("betterenchantcommand:piercing", bettercommands$piercing);
    }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void bettercommands$loadPiercing(ValueInput input, CallbackInfo ci) {
        bettercommands$piercing = Math.max(0, input.getIntOr("betterenchantcommand:piercing", getPierceLevel()));
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"))
    private void bettercommands$scaleFlameHit(Entity victim, float seconds, Operation<Void> original) {
        ItemStack weapon = getWeaponItem();
        int level = weapon == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(
                victim.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FLAME), weapon);
        original.call(victim, seconds * Math.max(1, level));
    }
}
