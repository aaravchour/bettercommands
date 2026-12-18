package com.ravistarr.bettercommands.usability;

import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.Map;

/** Makes {@code /data get} results clickable: a click copies the data, ready to paste into a command. */
public final class ClickableResults {
    /** Message key, and which of its arguments holds the data. */
    private static final Map<String, Integer> DATA_QUERIES = Map.of(
        "commands.data.entity.query", 1,
        "commands.data.block.query", 3,
        "commands.data.storage.query", 1);

    private ClickableResults() {
    }

    public static Component decorate(Component message) {
        if (!BetterCommandsConfig.usability().clickableResults
            || !(message.getContents() instanceof TranslatableContents translatable)) {
            return message;
        }
        Integer index = DATA_QUERIES.get(translatable.getKey());
        if (index == null || translatable.getArgs().length <= index) {
            return message;
        }
        Object data = translatable.getArgs()[index];
        String text = data instanceof Component component ? component.getString() : String.valueOf(data);
        return message.copy().withStyle(style -> style
            .withClickEvent(new ClickEvent.CopyToClipboard(text))
            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to copy"))));
    }
}
