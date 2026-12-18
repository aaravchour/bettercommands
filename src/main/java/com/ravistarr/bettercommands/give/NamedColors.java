package com.ravistarr.bettercommands.give;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;

/** The 16 dye colors as RGB, for {@code dyed_color} and the plain-word {@code color} option. */
public final class NamedColors {
    public static final Map<String, Integer> DYES = dyes();

    private NamedColors() {
    }

    private static Map<String, Integer> dyes() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("white", 0xF9FFFE);
        map.put("orange", 0xF9801D);
        map.put("magenta", 0xC74EBD);
        map.put("light_blue", 0x3AB3DA);
        map.put("yellow", 0xFED83D);
        map.put("lime", 0x80C71F);
        map.put("pink", 0xF38BAA);
        map.put("gray", 0x474F52);
        map.put("light_gray", 0x9D9D97);
        map.put("cyan", 0x169C9C);
        map.put("purple", 0x8932B8);
        map.put("blue", 0x3C44AA);
        map.put("brown", 0x835432);
        map.put("green", 0x5E7C16);
        map.put("red", 0xB02E26);
        map.put("black", 0x1D1D21);
        return java.util.Collections.unmodifiableMap(map);
    }

    /** A dye name, {@code #RRGGBB}, {@code RRGGBB} after a {@code #}, or a decimal number. */
    public static OptionalInt parse(String text) {
        String value = text.toLowerCase(Locale.ROOT);
        Integer dye = DYES.get(value);
        if (dye != null) {
            return OptionalInt.of(dye);
        }
        try {
            if (value.startsWith("#") && value.length() == 7) {
                return OptionalInt.of(Integer.parseInt(value.substring(1), 16));
            }
            if (value.startsWith("0x") && value.length() == 8) {
                return OptionalInt.of(Integer.parseInt(value.substring(2), 16));
            }
            int decimal = Integer.parseInt(value);
            return decimal >= 0 && decimal <= 0xFFFFFF ? OptionalInt.of(decimal) : OptionalInt.empty();
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
