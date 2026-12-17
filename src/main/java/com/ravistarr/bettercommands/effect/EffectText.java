package com.ravistarr.bettercommands.effect;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import com.ravistarr.bettercommands.util.NumeralFormatter;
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
        String formatted = NumeralFormatter.formatLevel(level, BetterCommandsConfig.get().numeralStyle());
        return Component.translatable("potion.withAmplifier", copy, Component.literal(formatted));
    }
}
