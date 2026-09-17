package com.ravistarr.bettereffectcommand.util;

import com.ravistarr.bettereffectcommand.config.BetterEffectCommandConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class EffectText {
    private EffectText() {
    }

    public static MutableComponent withAmplifier(Component name, int amplifier) {
        MutableComponent copy = name.copy();
        if (amplifier <= 0) {
            return copy;
        }

        long level = EffectScaling.levelFromAmplifier(amplifier);
        String formatted = NumeralFormatter.formatLevel(level, BetterEffectCommandConfig.get().numeralStyle());
        return Component.translatable("potion.withAmplifier", copy, Component.literal(formatted));
    }
}
