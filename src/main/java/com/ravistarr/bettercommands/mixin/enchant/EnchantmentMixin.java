package com.ravistarr.bettercommands.mixin.enchant;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.config.NumeralStyle;
import com.ravistarr.bettercommands.util.NumeralFormatter;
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
    private static MutableComponent bettercommands$modifyLevelDisplay(String translationKey) {
        String prefix = "enchantment.level.";

        if (translationKey.startsWith(prefix)) {
            try {
                int level = Integer.parseInt(translationKey.substring(prefix.length()));
                NumeralStyle style = BetterCommandsConfig.get().numeralStyle();

                if (style == NumeralStyle.ARABIC) {
                    return Component.literal(Integer.toString(level));
                }

                if (level >= 1 && level <= 10) {
                    return Component.translatable(translationKey);
                }

                return Component.literal(NumeralFormatter.formatLevel(level, NumeralStyle.ROMAN));

            } catch (NumberFormatException e) {
            }
        }

        return Component.translatable(translationKey);
    }
}
