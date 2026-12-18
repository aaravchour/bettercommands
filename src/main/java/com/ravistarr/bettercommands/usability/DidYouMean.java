package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * "Did you mean ...?" hints for mistyped names in any command, with a click that puts the fixed
 * command back in the chat box. Parse errors are matched against what tab completion would have
 * offered at that spot; unknown registry IDs found while running are matched against the registry.
 */
public final class DidYouMean {
    /** The command a player is running right now, so errors raised while it runs can offer a fix. */
    public static final ThreadLocal<String> CURRENT_COMMAND = new ThreadLocal<>();

    private static final Set<String> UNKNOWN_ID_KEYS = Set.of(
        "argument.resource.not_found", "argument.resource_or_id.no_such_element", "argument.resource_tag.not_found");

    private DidYouMean() {
    }

    /** A parse error: the bad word starts at the error's cursor. */
    public static void afterParseError(CommandSourceStack source, String input, CommandSyntaxException error) {
        if (!enabled() || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // Some arguments look IDs up while parsing and leave the cursor after the ID.
        if (unknownId(source, error.getRawMessage(), input)) {
            return;
        }
        if (error.getCursor() < 0) {
            return;
        }
        int cursor = Math.min(error.getCursor(), input.length());
        String word = wordAt(input, cursor);
        if (word.isEmpty()) {
            return;
        }
        Suggestions suggestions = source.getServer().getCommands().suggestionBox()
            .parse(input.substring(0, cursor), new ServerPlayerSuggestionContext(player) {
                // Offer what this source may run, which can differ from the player's own level.
                @Override
                public PermissionSet permissions() {
                    return source.permissions();
                }
            })
            .computeSuggestions().getNow(null);
        if (suggestions == null) {
            return;
        }
        closest(word, suggestions.getList().stream().map(Suggestion::getText)).ifPresent(best ->
            source.sendFailure(hint(best, input.substring(0, cursor) + best + input.substring(cursor + word.length()))));
    }

    /** An error while running: "Can't find element 'x' of type 'y'" names the ID and its registry. */
    public static void afterError(CommandSourceStack source, Message message) {
        if (enabled() && source.getEntity() instanceof ServerPlayer) {
            unknownId(source, message, CURRENT_COMMAND.get());
        }
    }

    /** Handles an "unknown ID" message; returns whether it was one. */
    private static boolean unknownId(CommandSourceStack source, Message message, @Nullable String command) {
        if (!(message instanceof Component component)
            || !(component.getContents() instanceof TranslatableContents translatable)
            || !UNKNOWN_ID_KEYS.contains(translatable.getKey())
            || translatable.getArgs().length < 2) {
            return false;
        }
        String typed = plain(translatable.getArgs()[0]);
        Identifier registryId = Identifier.tryParse(plain(translatable.getArgs()[1]));
        if (typed.isEmpty() || registryId == null) {
            return false;
        }
        Optional<? extends Registry<?>> registry = source.getServer().registryAccess()
            .lookup(ResourceKey.createRegistryKey(registryId));
        if (registry.isEmpty()) {
            return false;
        }
        Stream<String> ids = registry.get().keySet().stream().map(Identifier::toString);
        closest(typed, ids).ifPresent(best -> source.sendFailure(hint(best, fixedCommand(command, typed, best))));
        return true;
    }

    private static boolean enabled() {
        return BetterCommandsConfig.usability().didYouMean;
    }

    private static String plain(Object argument) {
        return argument instanceof Component component ? component.getString() : String.valueOf(argument);
    }

    /** The command being run with the mistyped ID replaced, or null when it can't be found in it. */
    private static @Nullable String fixedCommand(@Nullable String command, String typed, String best) {
        if (command == null) {
            return null;
        }
        for (String form : List.of(typed, path(typed))) {
            int at = indexOfWord(command, form);
            if (at >= 0) {
                return command.substring(0, at) + best + command.substring(at + form.length());
            }
        }
        return null;
    }

    private static int indexOfWord(String command, String word) {
        int from = 0;
        while (true) {
            int at = command.indexOf(word, from);
            if (at < 0) {
                return -1;
            }
            int end = at + word.length();
            boolean startOk = at == 0 || isBoundary(command.charAt(at - 1));
            boolean endOk = end == command.length() || isBoundary(command.charAt(end));
            if (startOk && endOk) {
                return at;
            }
            from = at + 1;
        }
    }

    private static boolean isBoundary(char c) {
        return Character.isWhitespace(c) || "[]{}(),=\"'".indexOf(c) >= 0;
    }

    private static Component hint(String best, @Nullable String fixed) {
        MutableComponent text = Component.literal("Did you mean ").withStyle(ChatFormatting.YELLOW)
            .append(Component.literal(best).withStyle(ChatFormatting.WHITE))
            .append("?");
        if (fixed != null) {
            String command = "/" + fixed;
            text.append(" ").append(Component.literal("[Fix]").withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.SuggestCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(command)))));
        }
        return text;
    }

    /** The word starting at {@code cursor}: up to a space or a bracket, brace or comma. */
    static String wordAt(String input, int cursor) {
        int end = cursor;
        while (end < input.length() && !isBoundary(input.charAt(end))) {
            end++;
        }
        return input.substring(cursor, end);
    }

    /**
     * The candidate closest to {@code typed}, if close enough to be a typo. Case, underscores and the
     * {@code minecraft:} namespace are ignored, so {@code keepInventory} finds {@code keep_inventory}.
     */
    public static Optional<String> closest(String typed, Stream<String> candidates) {
        String wanted = normalize(typed);
        if (wanted.isEmpty()) {
            return Optional.empty();
        }
        int allowed = wanted.length() <= 4 ? 1 : wanted.length() <= 8 ? 2 : 3;
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String candidate : (Iterable<String>) candidates::iterator) {
            if (candidate.equals(typed)) {
                return Optional.empty();
            }
            int distance = distance(wanted, normalize(candidate), allowed);
            if (distance < bestDistance || distance == bestDistance && best != null && candidate.length() < best.length()) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return bestDistance <= allowed ? Optional.ofNullable(best) : Optional.empty();
    }

    private static String path(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    private static String normalize(String id) {
        String path = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
        return path.toLowerCase(Locale.ROOT).replace("_", "");
    }

    /** Damerau-Levenshtein distance (adjacent swaps count once), giving up above {@code limit}. */
    static int distance(String a, String b, int limit) {
        if (Math.abs(a.length() - b.length()) > limit) {
            return limit + 1;
        }
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            d[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            d[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }
        return d[a.length()][b.length()];
    }
}
