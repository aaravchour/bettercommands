package com.ravistarr.bettercommands.give;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;

/**
 * Plain-word item options for {@code /give <player> <item> [count] with ...}, for example
 * {@code with enchant sharpness 10 name "&6Excalibur" unbreakable lore "Forged in lava"}.
 * Each keyword sets a data component, so the result is the same as typing the bracket syntax.
 */
public final class GiveOptions {
    private static final DynamicCommandExceptionType UNKNOWN_OPTION = new DynamicCommandExceptionType(
        word -> Component.literal("Unknown option '" + word + "'. Options: " + String.join(", ", keywords())));
    private static final DynamicCommandExceptionType EXPECTED = new DynamicCommandExceptionType(
        what -> Component.literal("Expected " + what));
    private static final DynamicCommandExceptionType UNKNOWN_ID = new DynamicCommandExceptionType(
        id -> Component.literal("Unknown ID '" + id + "'"));
    private static final SimpleCommandExceptionType NOTHING = new SimpleCommandExceptionType(
        Component.literal("Expected at least one option after 'with'"));

    /** What a keyword's next word must be. */
    enum Slot {
        ENCHANTMENT("an enchantment", false), LEVEL("a level", true),
        TEXT("text (use quotes for spaces)", false), NUMBER("a number", false), INTEGER("a whole number", false),
        COLOR("a color: a dye name, #RRGGBB or a number", false), POTION("a potion", false),
        EFFECT("an effect", false), SECONDS("seconds, or 'infinite'", true), ATTRIBUTE("an attribute", false),
        OPERATION("an operation", true), EQUIPMENT_SLOT("a slot", true);

        final String description;
        final boolean optional;

        Slot(String description, boolean optional) {
            this.description = description;
            this.optional = optional;
        }
    }

    static final Map<String, List<Slot>> KEYWORDS = keywordTable();

    private static Map<String, List<Slot>> keywordTable() {
        Map<String, List<Slot>> map = new LinkedHashMap<>();
        map.put("enchant", List.of(Slot.ENCHANTMENT, Slot.LEVEL));
        map.put("name", List.of(Slot.TEXT));
        map.put("lore", List.of(Slot.TEXT));
        map.put("unbreakable", List.of());
        map.put("glint", List.of());
        map.put("noglint", List.of());
        map.put("damage", List.of(Slot.INTEGER));
        map.put("color", List.of(Slot.COLOR));
        map.put("potion", List.of(Slot.POTION));
        map.put("effect", List.of(Slot.EFFECT, Slot.SECONDS, Slot.LEVEL));
        map.put("attribute", List.of(Slot.ATTRIBUTE, Slot.NUMBER, Slot.OPERATION, Slot.EQUIPMENT_SLOT));
        return java.util.Collections.unmodifiableMap(map);
    }

    static List<String> keywords() {
        return List.copyOf(KEYWORDS.keySet());
    }

    private static final List<String> OPERATIONS = Arrays.stream(AttributeModifier.Operation.values())
        .map(AttributeModifier.Operation::getSerializedName).toList();
    private static final List<String> SLOTS = Arrays.stream(EquipmentSlotGroup.values())
        .map(EquipmentSlotGroup::getSerializedName).toList();

    private GiveOptions() {
    }

    /** One word of the options, with where it starts in the full command. */
    public record Word(String text, int start, boolean quoted) {
    }

    public static List<Word> split(String input, int start) throws CommandSyntaxException {
        StringReader reader = new StringReader(input);
        reader.setCursor(start);
        List<Word> words = new ArrayList<>();
        while (true) {
            reader.skipWhitespace();
            if (!reader.canRead()) {
                return words;
            }
            int wordStart = reader.getCursor();
            if (StringReader.isQuotedStringStart(reader.peek())) {
                words.add(new Word(reader.readQuotedString(), wordStart, true));
            } else {
                while (reader.canRead() && reader.peek() != ' ') {
                    reader.skip();
                }
                words.add(new Word(input.substring(wordStart, reader.getCursor()), wordStart, false));
            }
        }
    }

    /** Applies the options in {@code input} from {@code start} to {@code stack}. */
    public static void apply(ItemStack stack, String input, int start, HolderGetter.Provider registries)
        throws CommandSyntaxException {
        List<Word> words = split(input, start);
        if (words.isEmpty()) {
            throw NOTHING.createWithContext(reader(input, start));
        }
        int modifierIndex = 0;
        int i = 0;
        while (i < words.size()) {
            Word keyword = words.get(i++);
            String name = keyword.text().toLowerCase(Locale.ROOT);
            List<Slot> slots = KEYWORDS.get(name);
            if (slots == null || keyword.quoted()) {
                throw UNKNOWN_OPTION.createWithContext(reader(input, keyword.start()), keyword.text());
            }
            List<Word> args = new ArrayList<>();
            for (Slot slot : slots) {
                if (i < words.size() && (!slot.optional || accepts(slot, words.get(i)))) {
                    args.add(words.get(i++));
                } else if (!slot.optional) {
                    throw EXPECTED.createWithContext(reader(input, input.length()), slot.description);
                } else {
                    break;
                }
            }
            switch (name) {
                case "enchant" -> {
                    Holder<Enchantment> enchantment = lookup(registries, Registries.ENCHANTMENT, args.get(0), input);
                    int level = args.size() > 1 ? positive(args.get(1), input) : 1;
                    ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(
                        stack.getOrDefault(stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)
                            ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
                    enchantments.set(enchantment, level);
                    stack.set(stack.is(net.minecraft.world.item.Items.ENCHANTED_BOOK)
                        ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS, enchantments.toImmutable());
                }
                case "name" -> stack.set(DataComponents.CUSTOM_NAME,
                    formatted(args.get(0).text()).withStyle(style -> style.withItalic(false)));
                case "lore" -> stack.set(DataComponents.LORE,
                    stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).withLineAdded(formatted(args.get(0).text())));
                case "unbreakable" -> stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                case "glint" -> stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                case "noglint" -> stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
                case "damage" -> stack.set(DataComponents.DAMAGE, nonNegative(args.get(0), input));
                case "color" -> {
                    OptionalInt rgb = NamedColors.parse(args.get(0).text());
                    if (rgb.isEmpty()) {
                        throw EXPECTED.createWithContext(reader(input, args.get(0).start()), Slot.COLOR.description);
                    }
                    stack.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb.getAsInt()));
                }
                case "potion" -> {
                    Holder<Potion> potion = lookup(registries, Registries.POTION, args.get(0), input);
                    stack.set(DataComponents.POTION_CONTENTS,
                        stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).withPotion(potion));
                }
                case "effect" -> {
                    Holder<MobEffect> effect = lookup(registries, Registries.MOB_EFFECT, args.get(0), input);
                    int ticks = args.size() > 1 ? seconds(args.get(1), input) : 30 * 20;
                    int level = args.size() > 2 ? positive(args.get(2), input) : 1;
                    stack.set(DataComponents.POTION_CONTENTS,
                        stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                            .withEffectAdded(new MobEffectInstance(effect, ticks, level - 1)));
                }
                case "attribute" -> {
                    Holder<Attribute> attribute = lookup(registries, Registries.ATTRIBUTE, args.get(0), input);
                    double amount = number(args.get(1), input);
                    AttributeModifier.Operation operation = args.size() > 2
                        ? AttributeModifier.Operation.valueOf(args.get(2).text().toUpperCase(Locale.ROOT))
                        : AttributeModifier.Operation.ADD_VALUE;
                    EquipmentSlotGroup slot = args.size() > 3 ? slot(args.get(3).text()) : EquipmentSlotGroup.ANY;
                    Identifier id = Identifier.fromNamespaceAndPath("bettercommands", "give_" + modifierIndex++);
                    stack.set(DataComponents.ATTRIBUTE_MODIFIERS,
                        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                            .withModifierAdded(attribute, new AttributeModifier(id, amount, operation), slot));
                }
                default -> throw UNKNOWN_OPTION.createWithContext(reader(input, keyword.start()), keyword.text());
            }
        }
    }

    private static boolean accepts(Slot slot, Word word) {
        String text = word.text().toLowerCase(Locale.ROOT);
        return switch (slot) {
            case LEVEL -> text.chars().allMatch(Character::isDigit) && !text.isEmpty();
            case SECONDS -> text.equals("infinite") || (text.chars().allMatch(Character::isDigit) && !text.isEmpty());
            case OPERATION -> OPERATIONS.contains(text);
            case EQUIPMENT_SLOT -> SLOTS.contains(text);
            default -> true;
        };
    }

    private static <T> Holder<T> lookup(HolderGetter.Provider registries, ResourceKey<? extends Registry<T>> registry,
                                        Word word, String input) throws CommandSyntaxException {
        Identifier id = Identifier.tryParse(word.text().toLowerCase(Locale.ROOT));
        if (id == null) {
            throw UNKNOWN_ID.createWithContext(reader(input, word.start()), word.text());
        }
        return registries.lookupOrThrow(registry).get(ResourceKey.create(registry, id))
            .orElseThrow(() -> UNKNOWN_ID.createWithContext(reader(input, word.start()), word.text()));
    }

    private static int positive(Word word, String input) throws CommandSyntaxException {
        int value = integer(word, input);
        if (value < 1) {
            throw EXPECTED.createWithContext(reader(input, word.start()), "a number of at least 1");
        }
        return value;
    }

    private static int nonNegative(Word word, String input) throws CommandSyntaxException {
        int value = integer(word, input);
        if (value < 0) {
            throw EXPECTED.createWithContext(reader(input, word.start()), "a number of at least 0");
        }
        return value;
    }

    private static int integer(Word word, String input) throws CommandSyntaxException {
        try {
            return Integer.parseInt(word.text());
        } catch (NumberFormatException e) {
            throw EXPECTED.createWithContext(reader(input, word.start()), Slot.INTEGER.description);
        }
    }

    private static double number(Word word, String input) throws CommandSyntaxException {
        try {
            double value = Double.parseDouble(word.text());
            if (Double.isFinite(value)) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // Reported below.
        }
        throw EXPECTED.createWithContext(reader(input, word.start()), Slot.NUMBER.description);
    }

    private static int seconds(Word word, String input) throws CommandSyntaxException {
        if (word.text().equalsIgnoreCase("infinite")) {
            return MobEffectInstance.INFINITE_DURATION;
        }
        int seconds = positive(word, input);
        return seconds > Integer.MAX_VALUE / 20 ? Integer.MAX_VALUE : seconds * 20;
    }

    private static EquipmentSlotGroup slot(String name) {
        for (EquipmentSlotGroup group : EquipmentSlotGroup.values()) {
            if (group.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) {
                return group;
            }
        }
        return EquipmentSlotGroup.ANY;
    }

    /** Text with {@code &} formatting codes, such as {@code &6&lGold}. {@code &&} writes a single {@code &}. */
    public static MutableComponent formatted(String text) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '&' && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                ChatFormatting format = code == '&' ? null : ChatFormatting.getByCode(code);
                if (code == '&') {
                    run.append('&');
                    i++;
                    continue;
                }
                if (format != null) {
                    if (!run.isEmpty()) {
                        result.append(Component.literal(run.toString()).withStyle(style));
                        run.setLength(0);
                    }
                    // Like legacy codes: a color or &r clears earlier formatting.
                    style = format == ChatFormatting.RESET ? Style.EMPTY
                        : "0123456789abcdef".indexOf(code) >= 0 ? Style.EMPTY.applyFormat(format) : style.applyFormat(format);
                    i++;
                    continue;
                }
            }
            run.append(c);
        }
        if (!run.isEmpty() || result.getSiblings().isEmpty()) {
            result.append(Component.literal(run.toString()).withStyle(style));
        }
        return result;
    }

    private static StringReader reader(String input, int cursor) {
        StringReader reader = new StringReader(input);
        reader.setCursor(Math.min(cursor, input.length()));
        return reader;
    }

    /** Tab completion for the options: keywords, then IDs and values for whichever keyword is open. */
    public static CompletableFuture<Suggestions> suggest(CommandContext<? extends SuggestionContext> context,
                                                         SuggestionsBuilder builder) {
        String input = builder.getInput();
        int start = builder.getStart();
        int tokenStart = input.length();
        while (tokenStart > start && input.charAt(tokenStart - 1) != ' ') {
            tokenStart--;
        }
        List<Word> before;
        try {
            before = split(input.substring(0, tokenStart), start);
        } catch (CommandSyntaxException e) {
            return Suggestions.empty();
        }
        SuggestionsBuilder at = builder.createOffset(tokenStart);
        List<Slot> expected = expectedSlots(before);
        List<CompletableFuture<Suggestions>> futures = new ArrayList<>();
        boolean keywordAllowed = expected.isEmpty() || expected.get(0).optional;
        for (Slot slot : expected) {
            futures.add(suggestSlot(context, slot, builder.createOffset(tokenStart)));
            if (!slot.optional) {
                break;
            }
        }
        if (keywordAllowed) {
            String typed = at.getRemaining().toLowerCase(Locale.ROOT);
            SuggestionsBuilder keywordBuilder = builder.createOffset(tokenStart);
            for (String keyword : KEYWORDS.keySet()) {
                if (keyword.startsWith(typed)) {
                    keywordBuilder.suggest(keyword);
                }
            }
            futures.add(keywordBuilder.buildFuture());
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).thenApply(ignored ->
            Suggestions.merge(input, futures.stream().map(CompletableFuture::join).toList()));
    }

    /**
     * The slots the next word may fill, given the complete words before it. Empty means a keyword
     * is expected. Several optional slots in a row are all offered.
     */
    static List<Slot> expectedSlots(List<Word> words) {
        List<Slot> pending = List.of();
        for (Word word : words) {
            List<Slot> next = null;
            for (int s = 0; s < pending.size(); s++) {
                Slot slot = pending.get(s);
                if (!slot.optional || accepts(slot, word)) {
                    next = pending.subList(s + 1, pending.size());
                    break;
                }
            }
            if (next == null) {
                List<Slot> slots = KEYWORDS.get(word.text().toLowerCase(Locale.ROOT));
                next = slots == null ? List.of() : slots;
            }
            pending = next;
        }
        if (pending.isEmpty()) {
            return pending;
        }
        // A required slot comes first: offer only it. Otherwise offer each optional slot in turn.
        if (!pending.get(0).optional) {
            return List.of(pending.get(0));
        }
        return pending;
    }

    private static CompletableFuture<Suggestions> suggestSlot(CommandContext<? extends SuggestionContext> context,
                                                              Slot slot, SuggestionsBuilder builder) {
        SuggestionContext source = context.getSource();
        return switch (slot) {
            case ENCHANTMENT -> source.suggestRegistryElements(context, Registries.ENCHANTMENT,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case POTION -> source.suggestRegistryElements(context, Registries.POTION,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case EFFECT -> source.suggestRegistryElements(context, Registries.MOB_EFFECT,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case ATTRIBUTE -> source.suggestRegistryElements(context, Registries.ATTRIBUTE,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case COLOR -> words(builder, NamedColors.DYES.keySet());
            case OPERATION -> words(builder, OPERATIONS);
            case EQUIPMENT_SLOT -> words(builder, SLOTS);
            case SECONDS -> words(builder, List.of("30", "60", "300", "infinite"));
            case LEVEL -> words(builder, List.of("1", "5", "10", "100"));
            case TEXT -> words(builder, List.of("\""));
            default -> builder.buildFuture();
        };
    }

    private static CompletableFuture<Suggestions> words(SuggestionsBuilder builder, Iterable<String> options) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.startsWith(typed)) {
                builder.suggest(option);
            }
        }
        return builder.buildFuture();
    }
}
