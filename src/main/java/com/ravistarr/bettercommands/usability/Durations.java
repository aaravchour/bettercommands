package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Durations with more units: {@code t} ticks, {@code s} seconds, {@code m} minutes, {@code h} hours
 * and {@code d} Minecraft days (24000 ticks, as in vanilla), combinable as in {@code 1h30m}.
 */
public final class Durations {
    private static final Pattern WHOLE = Pattern.compile("(?:\\d+(?:\\.\\d+)?[tsmhd])+");
    private static final Pattern PART = Pattern.compile("(\\d+(?:\\.\\d+)?)([tsmhd])");

    private Durations() {
    }

    /** Ticks in {@code text}, or null if it isn't a duration like {@code 5m} or {@code 1h30m}. */
    public static @Nullable Long ticks(String text) {
        if (!WHOLE.matcher(text).matches()) {
            return null;
        }
        double ticks = 0;
        Matcher part = PART.matcher(text);
        while (part.find()) {
            double value = Double.parseDouble(part.group(1));
            ticks += value * switch (part.group(2).charAt(0)) {
                case 't' -> 1;
                case 's' -> 20;
                case 'm' -> 1200;
                case 'h' -> 72_000;
                default -> 24_000;
            };
        }
        return Math.round(ticks);
    }

    /**
     * Reads an extended duration (one with minutes or hours, or several parts) and returns its ticks.
     * Returns null, leaving the reader where it was, for anything vanilla already understands.
     */
    public static @Nullable Integer readExtended(StringReader reader, int min, int max)
        throws CommandSyntaxException {
        if (!BetterCommandsConfig.usability().timeUnits) {
            return null;
        }
        int start = reader.getCursor();
        String word = reader.readUnquotedString();
        Long ticks = ticks(word);
        boolean extended = ticks != null && (word.indexOf('m') >= 0 || word.indexOf('h') >= 0
            || PART.matcher(word).results().count() > 1);
        if (!extended) {
            reader.setCursor(start);
            return null;
        }
        if (ticks < min || ticks > max) {
            reader.setCursor(start);
            throw new SimpleCommandExceptionType(Component.literal("That duration is " + ticks
                + " ticks; it must be between " + min + " and " + max)).createWithContext(reader);
        }
        return (int) (long) ticks;
    }
}
