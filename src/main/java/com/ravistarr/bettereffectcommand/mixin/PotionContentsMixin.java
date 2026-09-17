package com.ravistarr.bettereffectcommand.mixin;

import com.ravistarr.bettereffectcommand.effect.EffectBehavior;
import com.ravistarr.bettereffectcommand.util.EffectScaling;
import com.ravistarr.bettereffectcommand.util.EffectText;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;
import java.util.function.BiConsumer;

@Mixin(PotionContents.class)
public abstract class PotionContentsMixin {
    @Inject(method = "getPotionDescription", at = @At("HEAD"), cancellable = true)
    private static void bettereffectcommand$formatEveryAmplifier(
        Holder<MobEffect> effect,
        int amplifier,
        CallbackInfoReturnable<MutableComponent> callback
    ) {
        callback.setReturnValue(EffectText.withAmplifier(effect.value().getDisplayName(), amplifier));
    }

    @Inject(method = "getColorOptional", at = @At("HEAD"), cancellable = true)
    private static void bettereffectcommand$avoidColorWeightOverflow(
        Iterable<MobEffectInstance> effects,
        CallbackInfoReturnable<OptionalInt> callback
    ) {
        long red = 0L;
        long green = 0L;
        long blue = 0L;
        long totalWeight = 0L;

        for (MobEffectInstance effect : effects) {
            if (!effect.isVisible()) {
                continue;
            }

            long weight = EffectScaling.levelFromAmplifier(effect.getAmplifier());
            int color = effect.getEffect().value().getColor();
            red = saturatingAdd(red, weight * ARGB.red(color));
            green = saturatingAdd(green, weight * ARGB.green(color));
            blue = saturatingAdd(blue, weight * ARGB.blue(color));
            totalWeight = saturatingAdd(totalWeight, weight);
        }

        OptionalInt result = totalWeight == 0L
            ? OptionalInt.empty()
            : OptionalInt.of(ARGB.color((int) (red / totalWeight), (int) (green / totalWeight), (int) (blue / totalWeight)));
        callback.setReturnValue(result);
    }

    @Redirect(
        method = "addPotionTooltip",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/effect/MobEffect;createModifiers(ILjava/util/function/BiConsumer;)V"
        )
    )
    private static void bettereffectcommand$showSafeAttributeAmounts(
        MobEffect effect,
        int amplifier,
        BiConsumer<Holder<Attribute>, AttributeModifier> consumer
    ) {
        effect.createModifiers(EffectBehavior.attributeAmplifier(effect, amplifier), consumer);
    }

    private static long saturatingAdd(long left, long right) {
        return Long.MAX_VALUE - left < right ? Long.MAX_VALUE : left + right;
    }
}
