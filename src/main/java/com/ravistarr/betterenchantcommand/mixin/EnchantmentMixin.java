package com.ravistarr.betterenchantcommand.mixin;

import com.ravistarr.betterenchantcommand.config.BetterEnchantCommandConfig;
import com.ravistarr.betterenchantcommand.util.RomanNumeralUtil;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {

    @Redirect(
        method = "getFullname",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"
        )
    )
    private static MutableComponent betterenchantcommand$modifyLevelDisplay(String translationKey) {
        String prefix = "enchantment.level.";

        if (translationKey.startsWith(prefix)) {
            try {
                int level = Integer.parseInt(translationKey.substring(prefix.length()));
                boolean useArabic = BetterEnchantCommandConfig.get().useArabicNumerals;

                if (useArabic) {
                    return Component.literal(RomanNumeralUtil.toDisplayString(level, true));
                }

                if (level >= 1 && level <= 10) {
                    return Component.translatable(translationKey);
                }

                return Component.literal(RomanNumeralUtil.toDisplayString(level, false));

            } catch (NumberFormatException e) {
            }
        }

        return Component.translatable(translationKey);
    }
}
