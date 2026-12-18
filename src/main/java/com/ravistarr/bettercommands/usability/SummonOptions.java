package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.ravistarr.bettercommands.give.GiveOptions;
import com.ravistarr.bettercommands.give.GiveOptions.Word;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Plain-word options for {@code /summon <entity> [pos] with ...}, such as
 * {@code name "&cBob" baby noai health 50 armor diamond hand diamond_sword}.
 */
public final class SummonOptions {
    public static final int MAX_COUNT = 100;
    private static final DynamicCommandExceptionType UNKNOWN_OPTION = new DynamicCommandExceptionType(
        word -> Component.literal("Unknown option '" + word + "'. Options: " + String.join(", ", keywords())));
    private static final DynamicCommandExceptionType EXPECTED = new DynamicCommandExceptionType(
        what -> Component.literal("Expected " + what));
    private static final DynamicCommandExceptionType UNKNOWN_ID = new DynamicCommandExceptionType(
        id -> Component.literal("Unknown ID '" + id + "'"));
    private static final DynamicCommandExceptionType NOT_SUPPORTED = new DynamicCommandExceptionType(
        what -> Component.literal("This entity can't " + what));

    enum Slot {
        TEXT("text (use quotes for spaces)", false), NUMBER("a number", false), INTEGER("a whole number", false),
        MATERIAL("an armor material", false), ITEM("an item", false), EFFECT("an effect", false),
        SECONDS("seconds, or 'infinite'", true), LEVEL("a level", true), WORD("a word", false),
        ATTRIBUTE("an attribute", false);

        final String description;
        final boolean optional;

        Slot(String description, boolean optional) {
            this.description = description;
            this.optional = optional;
        }
    }

    static final Map<String, List<Slot>> KEYWORDS = new LinkedHashMap<>();
    static {
        KEYWORDS.put("name", List.of(Slot.TEXT));
        KEYWORDS.put("baby", List.of());
        KEYWORDS.put("adult", List.of());
        KEYWORDS.put("noai", List.of());
        KEYWORDS.put("silent", List.of());
        KEYWORDS.put("invulnerable", List.of());
        KEYWORDS.put("glowing", List.of());
        KEYWORDS.put("nogravity", List.of());
        KEYWORDS.put("persistent", List.of());
        KEYWORDS.put("health", List.of(Slot.NUMBER));
        KEYWORDS.put("scale", List.of(Slot.NUMBER));
        KEYWORDS.put("attribute", List.of(Slot.ATTRIBUTE, Slot.NUMBER));
        KEYWORDS.put("armor", List.of(Slot.MATERIAL));
        KEYWORDS.put("hand", List.of(Slot.ITEM));
        KEYWORDS.put("offhand", List.of(Slot.ITEM));
        KEYWORDS.put("head", List.of(Slot.ITEM));
        KEYWORDS.put("effect", List.of(Slot.EFFECT, Slot.SECONDS, Slot.LEVEL));
        KEYWORDS.put("fire", List.of(Slot.INTEGER));
        KEYWORDS.put("tag", List.of(Slot.WORD));
        KEYWORDS.put("count", List.of(Slot.INTEGER));
    }

    static final List<String> MATERIALS = List.of(
        "leather", "chainmail", "copper", "iron", "golden", "diamond", "netherite");
    private static final List<String> ARMOR_PIECES = List.of("helmet", "chestplate", "leggings", "boots");
    private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private SummonOptions() {
    }

    static List<String> keywords() {
        return List.copyOf(KEYWORDS.keySet());
    }

    /** One option with its words, checked as far as it can be without an entity. */
    public record Option(String keyword, Word at, List<Word> args) {
    }

    /** Splits the options and checks each keyword has what it needs. */
    public static List<Option> parse(String input, int start) throws CommandSyntaxException {
        List<Word> words = GiveOptions.split(input, start);
        List<Option> options = new ArrayList<>();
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
                    throw EXPECTED.createWithContext(reader(input, input.length()), slot.description + " after " + name);
                }
            }
            options.add(new Option(name, keyword, args));
        }
        return options;
    }

    /** How many entities to summon: the {@code count} option, or 1. */
    public static int count(List<Option> options, String input) throws CommandSyntaxException {
        int count = 1;
        for (Option option : options) {
            if (option.keyword().equals("count")) {
                count = integer(option.args().get(0), input);
                if (count < 1 || count > MAX_COUNT) {
                    throw EXPECTED.createWithContext(reader(input, option.args().get(0).start()),
                        "a count from 1 to " + MAX_COUNT);
                }
            }
        }
        return count;
    }

    /** Applies the options to a freshly summoned entity. */
    public static void apply(Entity entity, List<Option> options, String input, HolderGetter.Provider registries)
        throws CommandSyntaxException {
        for (Option option : options) {
            List<Word> args = option.args();
            switch (option.keyword()) {
                case "name" -> {
                    entity.setCustomName(GiveOptions.formatted(args.get(0).text()));
                    entity.setCustomNameVisible(true);
                }
                case "baby", "adult" -> {
                    boolean baby = option.keyword().equals("baby");
                    mob(entity, option, input, "be a baby").setBaby(baby);
                    if (((Mob) entity).isBaby() != baby) {
                        throw NOT_SUPPORTED.createWithContext(reader(input, option.at().start()),
                            baby ? "be a baby" : "be an adult");
                    }
                }
                case "noai" -> mob(entity, option, input, "have its AI turned off").setNoAi(true);
                case "persistent" -> mob(entity, option, input, "be made persistent").setPersistenceRequired();
                case "silent" -> entity.setSilent(true);
                case "invulnerable" -> entity.setPermanentlyInvulnerable(true);
                case "glowing" -> entity.setGlowingTag(true);
                case "nogravity" -> entity.setNoGravity(true);
                case "health" -> {
                    float health = (float) positiveNumber(args.get(0), input);
                    attribute(entity, option, input, Attributes.MAX_HEALTH).setBaseValue(health);
                    ((LivingEntity) entity).setHealth(health);
                }
                case "scale" -> attribute(entity, option, input, Attributes.SCALE)
                    .setBaseValue(positiveNumber(args.get(0), input));
                case "attribute" -> attribute(entity, option, input,
                    lookup(registries, Registries.ATTRIBUTE, args.get(0), input))
                    .setBaseValue(number(args.get(1), input));
                case "armor" -> {
                    String material = args.get(0).text().toLowerCase(Locale.ROOT);
                    LivingEntity living = living(entity, option, input, "wear armor");
                    for (int piece = 0; piece < ARMOR_PIECES.size(); piece++) {
                        Word id = new Word(material + "_" + ARMOR_PIECES.get(piece), args.get(0).start(), false);
                        living.setItemSlot(ARMOR_SLOTS.get(piece),
                            new ItemStack(lookup(registries, Registries.ITEM, id, input)));
                    }
                }
                case "hand", "offhand", "head" -> {
                    EquipmentSlot slot = switch (option.keyword()) {
                        case "hand" -> EquipmentSlot.MAINHAND;
                        case "offhand" -> EquipmentSlot.OFFHAND;
                        default -> EquipmentSlot.HEAD;
                    };
                    Holder<Item> item = lookup(registries, Registries.ITEM, args.get(0), input);
                    living(entity, option, input, "hold items").setItemSlot(slot, new ItemStack(item));
                }
                case "effect" -> {
                    Holder<MobEffect> effect = lookup(registries, Registries.MOB_EFFECT, args.get(0), input);
                    int duration = args.size() > 1 && accepts(Slot.SECONDS, args.get(1))
                        ? seconds(args.get(1), input) : MobEffectInstance.INFINITE_DURATION;
                    Word levelWord = args.size() > 2 ? args.get(2)
                        : args.size() > 1 && !accepts(Slot.SECONDS, args.get(1)) ? args.get(1) : null;
                    int level = levelWord == null ? 1 : Math.max(1, integer(levelWord, input));
                    living(entity, option, input, "have effects")
                        .addEffect(new MobEffectInstance(effect, duration, level - 1));
                }
                case "fire" -> entity.setRemainingFireTicks(Math.max(0, integer(args.get(0), input)) * 20);
                case "tag" -> entity.addTag(args.get(0).text());
                case "count" -> {
                    // Handled by count() before summoning.
                }
                default -> throw UNKNOWN_OPTION.createWithContext(reader(input, option.at().start()), option.keyword());
            }
        }
    }

    private static Mob mob(Entity entity, Option option, String input, String what) throws CommandSyntaxException {
        if (entity instanceof Mob mob) {
            return mob;
        }
        throw NOT_SUPPORTED.createWithContext(reader(input, option.at().start()), what);
    }

    private static LivingEntity living(Entity entity, Option option, String input, String what)
        throws CommandSyntaxException {
        if (entity instanceof LivingEntity living) {
            return living;
        }
        throw NOT_SUPPORTED.createWithContext(reader(input, option.at().start()), what);
    }

    private static AttributeInstance attribute(Entity entity, Option option, String input, Holder<Attribute> attribute)
        throws CommandSyntaxException {
        AttributeInstance instance = living(entity, option, input, "have attributes").getAttribute(attribute);
        if (instance == null) {
            throw NOT_SUPPORTED.createWithContext(reader(input, option.at().start()),
                "have " + attribute.getRegisteredName());
        }
        return instance;
    }

    private static boolean accepts(Slot slot, Word word) {
        String text = word.text().toLowerCase(Locale.ROOT);
        return switch (slot) {
            case LEVEL -> !text.isEmpty() && text.chars().allMatch(Character::isDigit);
            case SECONDS -> text.equals("infinite") || !text.isEmpty() && text.chars().allMatch(Character::isDigit);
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

    private static double positiveNumber(Word word, String input) throws CommandSyntaxException {
        double value = number(word, input);
        if (value <= 0) {
            throw EXPECTED.createWithContext(reader(input, word.start()), "a number above 0");
        }
        return value;
    }

    private static int seconds(Word word, String input) throws CommandSyntaxException {
        if (word.text().equalsIgnoreCase("infinite")) {
            return MobEffectInstance.INFINITE_DURATION;
        }
        int seconds = integer(word, input);
        return seconds > Integer.MAX_VALUE / 20 ? Integer.MAX_VALUE : Math.max(1, seconds) * 20;
    }

    private static StringReader reader(String input, int cursor) {
        StringReader reader = new StringReader(input);
        reader.setCursor(Math.min(cursor, input.length()));
        return reader;
    }

    /** Tab completion: keywords, then values for whichever keyword is open. */
    public static CompletableFuture<Suggestions> suggest(CommandContext<? extends SuggestionContext> context,
                                                         SuggestionsBuilder builder) {
        String input = builder.getInput();
        int tokenStart = input.length();
        while (tokenStart > builder.getStart() && input.charAt(tokenStart - 1) != ' ') {
            tokenStart--;
        }
        List<Word> before;
        try {
            before = GiveOptions.split(input.substring(0, tokenStart), builder.getStart());
        } catch (CommandSyntaxException e) {
            return Suggestions.empty();
        }
        List<Slot> pending = List.of();
        for (Word word : before) {
            List<Slot> next = null;
            for (int s = 0; s < pending.size(); s++) {
                if (!pending.get(s).optional || accepts(pending.get(s), word)) {
                    next = pending.subList(s + 1, pending.size());
                    break;
                }
            }
            if (next == null) {
                next = KEYWORDS.getOrDefault(word.text().toLowerCase(Locale.ROOT), List.of());
            }
            pending = next;
        }
        List<CompletableFuture<Suggestions>> futures = new ArrayList<>();
        boolean keywordAllowed = true;
        for (Slot slot : pending) {
            futures.add(suggestSlot(context, slot, builder.createOffset(tokenStart)));
            if (!slot.optional) {
                keywordAllowed = false;
                break;
            }
        }
        if (keywordAllowed) {
            futures.add(words(builder.createOffset(tokenStart), KEYWORDS.keySet()));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).thenApply(ignored ->
            Suggestions.merge(input, futures.stream().map(CompletableFuture::join).toList()));
    }

    private static CompletableFuture<Suggestions> suggestSlot(CommandContext<? extends SuggestionContext> context,
                                                              Slot slot, SuggestionsBuilder builder) {
        SuggestionContext source = context.getSource();
        return switch (slot) {
            case ITEM -> source.suggestRegistryElements(context, Registries.ITEM,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case EFFECT -> source.suggestRegistryElements(context, Registries.MOB_EFFECT,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case ATTRIBUTE -> source.suggestRegistryElements(context, Registries.ATTRIBUTE,
                SuggestionContext.ElementSuggestionType.ELEMENTS, builder);
            case MATERIAL -> words(builder, MATERIALS);
            case SECONDS -> words(builder, List.of("30", "60", "300", "infinite"));
            case LEVEL -> words(builder, List.of("1", "2", "5"));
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
