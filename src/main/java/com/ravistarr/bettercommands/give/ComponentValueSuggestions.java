package com.ravistarr.bettercommands.give;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Tab completion inside {@code item[component=...]} values, where vanilla suggests nothing:
 * enchantment, potion, effect and attribute IDs, modifier operations and slots, and dye colors.
 * It looks only at the text typed so far, so it works on both the client and the server.
 */
public final class ComponentValueSuggestions {
    private static final String SEPARATORS = "{}[],: \"";
    private static final List<String> POTION_KEYS = List.of("potion", "custom_color", "custom_effects", "custom_name");
    private static final List<String> EFFECT_KEYS = List.of("id", "amplifier", "duration", "ambient", "show_particles", "show_icon");
    private static final List<String> MODIFIER_KEYS = List.of("type", "amount", "operation", "id", "slot");

    private ComponentValueSuggestions() {
    }

    /** A suggestion provider for the value of {@code type} starting at {@code valueStart}, if there is one. */
    public static Optional<SuggestionContext.Provider> forComponent(DataComponentType<?> type, int valueStart) {
        if (type == DataComponents.ENCHANTMENTS || type == DataComponents.STORED_ENCHANTMENTS) {
            return Optional.of((context, builder) -> enchantments(context, builder.getInput(), valueStart));
        }
        if (type == DataComponents.POTION_CONTENTS) {
            return Optional.of((context, builder) -> potion(context, builder.getInput(), valueStart));
        }
        if (type == DataComponents.ATTRIBUTE_MODIFIERS) {
            return Optional.of((context, builder) -> modifiers(context, builder.getInput(), valueStart));
        }
        if (type == DataComponents.DYED_COLOR) {
            return Optional.of((context, builder) -> dyedColor(builder.getInput(), valueStart));
        }
        return Optional.empty();
    }

    /** Where the cursor is inside an SNBT value: the token being typed and what comes before it. */
    record Position(String input, int tokenStart, boolean quoted, Kind kind, String key) {
        String token() {
            return input.substring(tokenStart);
        }
    }

    enum Kind { VALUE_START, KEY, VALUE_OF_KEY, LIST_ITEM, OTHER }

    static Position locate(String input, int valueStart) {
        int tokenStart = input.length();
        while (tokenStart > valueStart && SEPARATORS.indexOf(input.charAt(tokenStart - 1)) < 0) {
            tokenStart--;
        }
        boolean quoted = tokenStart > valueStart && input.charAt(tokenStart - 1) == '"';
        int before = quoted ? tokenStart - 1 : tokenStart;
        while (before > valueStart && input.charAt(before - 1) == ' ') {
            before--;
        }
        if (before == valueStart) {
            return new Position(input, tokenStart, quoted, Kind.VALUE_START, "");
        }
        char previous = input.charAt(before - 1);
        if (previous == '{' || (previous == ',' && innermostOpen(input, valueStart, before - 1) == '{')) {
            return new Position(input, tokenStart, quoted, Kind.KEY, "");
        }
        if (previous == '[' || previous == ',') {
            return new Position(input, tokenStart, quoted, Kind.LIST_ITEM, "");
        }
        if (previous == ':') {
            int keyEnd = before - 1;
            while (keyEnd > valueStart && input.charAt(keyEnd - 1) == ' ') {
                keyEnd--;
            }
            if (keyEnd > valueStart && input.charAt(keyEnd - 1) == '"') {
                int open = input.lastIndexOf('"', keyEnd - 2);
                String key = open >= valueStart ? input.substring(open + 1, keyEnd - 1) : "";
                return new Position(input, tokenStart, quoted, Kind.VALUE_OF_KEY, key);
            }
            int keyStart = keyEnd;
            while (keyStart > valueStart && SEPARATORS.indexOf(input.charAt(keyStart - 1)) < 0) {
                keyStart--;
            }
            return new Position(input, tokenStart, quoted, Kind.VALUE_OF_KEY, input.substring(keyStart, keyEnd));
        }
        return new Position(input, tokenStart, quoted, Kind.OTHER, "");
    }

    /** The innermost unclosed bracket or brace before {@code end}, ignoring quoted text. */
    private static char innermostOpen(String input, int from, int end) {
        StringBuilder stack = new StringBuilder();
        boolean inQuote = false;
        for (int i = from; i < end; i++) {
            char c = input.charAt(i);
            if (c == '"' && (i == 0 || input.charAt(i - 1) != '\\')) {
                inQuote = !inQuote;
            } else if (!inQuote && (c == '{' || c == '[')) {
                stack.append(c);
            } else if (!inQuote && (c == '}' || c == ']') && !stack.isEmpty()) {
                stack.setLength(stack.length() - 1);
            }
        }
        return stack.isEmpty() ? 0 : stack.charAt(stack.length() - 1);
    }

    private static CompletableFuture<Suggestions> enchantments(CommandContext<? extends SuggestionContext> context, String input, int valueStart) {
        Position at = locate(input, valueStart);
        return switch (at.kind()) {
            case VALUE_START -> literal(at, List.of("{"));
            case KEY -> ids(context, at, Registries.ENCHANTMENT);
            default -> Suggestions.empty();
        };
    }

    private static CompletableFuture<Suggestions> potion(CommandContext<? extends SuggestionContext> context, String input, int valueStart) {
        Position at = locate(input, valueStart);
        return switch (at.kind()) {
            case VALUE_START -> at.token().isEmpty() && !at.quoted()
                ? literal(at, List.of("{", "\""))
                : ids(context, at, Registries.POTION);
            case KEY -> literal(at, innermostKeys(input, valueStart, at));
            case VALUE_OF_KEY -> switch (at.key()) {
                case "potion" -> ids(context, at, Registries.POTION);
                case "id" -> ids(context, at, Registries.MOB_EFFECT);
                default -> Suggestions.empty();
            };
            default -> Suggestions.empty();
        };
    }

    /** Inside custom_effects the keys are an effect's, elsewhere the potion's. */
    private static List<String> innermostKeys(String input, int valueStart, Position at) {
        return input.substring(valueStart, at.tokenStart()).contains("custom_effects") ? EFFECT_KEYS : POTION_KEYS;
    }

    private static CompletableFuture<Suggestions> modifiers(CommandContext<? extends SuggestionContext> context, String input, int valueStart) {
        Position at = locate(input, valueStart);
        return switch (at.kind()) {
            case VALUE_START -> literal(at, List.of("["));
            case LIST_ITEM -> literal(at, List.of("{"));
            case KEY -> literal(at, MODIFIER_KEYS);
            case VALUE_OF_KEY -> switch (at.key()) {
                case "type" -> ids(context, at, Registries.ATTRIBUTE);
                case "operation" -> literal(at, List.of(
                    AttributeModifier.Operation.ADD_VALUE.getSerializedName(),
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE.getSerializedName(),
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL.getSerializedName()));
                case "slot" -> literal(at, List.of(
                    EquipmentSlotGroup.ANY.getSerializedName(), EquipmentSlotGroup.MAINHAND.getSerializedName(),
                    EquipmentSlotGroup.OFFHAND.getSerializedName(), EquipmentSlotGroup.HAND.getSerializedName(),
                    EquipmentSlotGroup.HEAD.getSerializedName(), EquipmentSlotGroup.CHEST.getSerializedName(),
                    EquipmentSlotGroup.LEGS.getSerializedName(), EquipmentSlotGroup.FEET.getSerializedName(),
                    EquipmentSlotGroup.ARMOR.getSerializedName(), EquipmentSlotGroup.BODY.getSerializedName()));
                default -> Suggestions.empty();
            };
            default -> Suggestions.empty();
        };
    }

    private static CompletableFuture<Suggestions> dyedColor(String input, int valueStart) {
        Position at = locate(input, valueStart);
        if (at.kind() != Kind.VALUE_START || at.quoted()) {
            return Suggestions.empty();
        }
        SuggestionsBuilder builder = new SuggestionsBuilder(input, at.tokenStart());
        String typed = at.token();
        NamedColors.DYES.forEach((name, rgb) -> {
            String value = Integer.toString(rgb);
            if (value.startsWith(typed)) {
                builder.suggest(value, Component.literal(name));
            }
        });
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> literal(Position at, List<String> options) {
        SuggestionsBuilder builder = new SuggestionsBuilder(at.input(), at.tokenStart());
        String typed = at.token().toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.startsWith(typed)) {
                builder.suggest(option);
            }
        }
        return builder.buildFuture();
    }

    /**
     * Registry IDs, quoted: SNBT only takes {@code minecraft:x} in quotes. Inside an open quote the
     * bare ID is suggested; otherwise the whole {@code "id"} is.
     */
    private static <T> CompletableFuture<Suggestions> ids(CommandContext<? extends SuggestionContext> context, Position at,
                                                          ResourceKey<? extends Registry<T>> registry) {
        SuggestionsBuilder inner = new SuggestionsBuilder(at.input(), at.tokenStart());
        CompletableFuture<Suggestions> raw = context.getSource().suggestRegistryElements(
            context, registry, SuggestionContext.ElementSuggestionType.ELEMENTS, inner);
        if (at.quoted()) {
            return raw;
        }
        return raw.thenApply(suggestions -> {
            SuggestionsBuilder quoted = new SuggestionsBuilder(at.input(), at.tokenStart());
            for (Suggestion suggestion : suggestions.getList()) {
                Message tooltip = suggestion.getTooltip();
                quoted.suggest("\"" + suggestion.getText() + "\"", tooltip);
            }
            return quoted.build();
        });
    }
}
