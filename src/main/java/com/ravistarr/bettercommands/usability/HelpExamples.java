package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.config.BetterCommandsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.util.List;
import java.util.Map;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * {@code /help <command>} shows vanilla's syntax lines and then a few real examples. Clicking one
 * puts it in the chat box to edit and run.
 */
public final class HelpExamples {
    private static final SimpleCommandExceptionType FAILED = new SimpleCommandExceptionType(
        Component.translatable("commands.help.failed"));

    static final Map<String, List<String>> EXAMPLES = Map.ofEntries(
        Map.entry("give", List.of("give @s diamond_sword with enchant sharpness 5 name \"&bBlade\"",
            "give @a cooked_beef 64", "give @s stone 10000")),
        Map.entry("summon", List.of("summon zombie ~ ~ ~ with name \"Bob\" baby armor diamond",
            "summon villager ~ ~ ~ with noai invulnerable persistent", "summon lightning_bolt ^ ^ ^5")),
        Map.entry("effect", List.of("effect give @s speed 5m 1", "effect give @a night_vision infinite 0 true",
            "effect clear @s")),
        Map.entry("enchant", List.of("enchant @s sharpness 10", "enchant @p efficiency 5")),
        Map.entry("execute", List.of("execute as @a at @s run particle heart ~ ~2 ~",
            "execute if entities @e[type=zombie,distance=..32] 10.. run say So many zombies!",
            "execute if chance 0.1 run give @s diamond", "execute store result score @s deaths run data get entity @s DeathTime")),
        Map.entry("tp", List.of("tp @s 0 100 0", "tp @a @s", "tp @s ~ ~10 ~")),
        Map.entry("teleport", List.of("teleport @s 0 100 0", "teleport @e[type=cow] @s")),
        Map.entry("fill", List.of("fill ~-5 ~-1 ~-5 ~5 ~-1 ~5 stone", "fill ~-3 ~ ~-3 ~3 ~3 ~3 air replace water",
            "fill ~-5 ~ ~-5 ~5 ~5 ~5 glass hollow")),
        Map.entry("clone", List.of("clone 0 64 0 10 70 10 100 64 100", "clone ~ ~ ~ ~5 ~5 ~5 ~10 ~ ~ masked")),
        Map.entry("setblock", List.of("setblock ~ ~ ~ chest[facing=north]", "setblock ~ ~-1 ~ diamond_block replace")),
        Map.entry("locate", List.of("locate structure village_plains", "locate biome cherry_grove 20000",
            "locate poi minecraft:meeting")),
        Map.entry("gamerule", List.of("gamerule keep_inventory true", "gamerule advance_time false",
            "gamerule random_tick_speed 10")),
        Map.entry("kill", List.of("kill @e[type=item]", "kill @e[type=!player,distance=..20]")),
        Map.entry("time", List.of("time set day", "time set noon", "time add 5m")),
        Map.entry("weather", List.of("weather clear", "weather rain 10m", "weather thunder 1h")),
        Map.entry("attribute", List.of("attribute @s max_health base set 100",
            "attribute @s scale base set 2", "attribute @s movement_speed base reset")),
        Map.entry("scoreboard", List.of("scoreboard objectives add kills playerKillCount",
            "scoreboard objectives setdisplay sidebar kills", "scoreboard players add @s kills 1")),
        Map.entry("team", List.of("team add red", "team modify red color red", "team join red @s")),
        Map.entry("tellraw", List.of("tellraw @a {\"text\":\"Hello!\",\"color\":\"gold\"}",
            "tellraw @a [\"\",{\"selector\":\"@s\"},\" joined the game\"]")),
        Map.entry("title", List.of("title @a title {\"text\":\"Welcome\",\"color\":\"gold\"}",
            "title @a actionbar \"Get ready...\"", "title @a times 10 70 20")),
        Map.entry("particle", List.of("particle flame ~ ~1 ~ 0.5 0.5 0.5 0.01 50",
            "particle heart ~ ~2 ~ 0.3 0.3 0.3 0 5")),
        Map.entry("playsound", List.of("playsound entity.experience_orb.pickup master @a",
            "playsound block.note_block.pling record @s ~ ~ ~ 1 2")),
        Map.entry("data", List.of("data get entity @s SelectedItem", "data get block ~ ~-1 ~",
            "data merge entity @e[type=zombie,limit=1,sort=nearest] {NoAI:1b}")),
        Map.entry("item", List.of("item replace entity @s armor.head with diamond_helmet",
            "item replace block ~ ~ ~ container.0 with apple 16")),
        Map.entry("spawnpoint", List.of("spawnpoint @s", "spawnpoint @a 0 64 0")),
        Map.entry("worldborder", List.of("worldborder set 1000", "worldborder center 0 0",
            "worldborder set 100 60")),
        Map.entry("bettercommands", List.of("bettercommands copy", "bettercommands undo",
            "bettercommands give maxTotalCount 1000000")));

    private HelpExamples() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("help").then(argument("command", StringArgument.greedyString()).executes(ctx -> {
            CommandSourceStack source = ctx.getSource();
            ParseContext parseContext = ParseContext.of(source);
            ParseBox parseBox = source.getServer().getCommands().parseBox();
            ParseBox.Result command = parseBox.parse(StringArgument.getString(ctx, "command"), parseContext);
            if (command.isEmpty()) {
                throw FAILED.create();
            }
            Map<?, String> usage = parseBox.getSmartUsage(command, parseContext);
            for (String line : usage.values()) {
                source.sendSuccess(() -> Component.literal("/" + command.commandString() + " " + line), false);
            }
            sendExamples(source, command.commandString());
            return usage.size();
        })));
    }

    static void sendExamples(CommandSourceStack source, String command) {
        if (!BetterCommandsConfig.usability().helpExamples) {
            return;
        }
        String root = command.strip().split(" ", 2)[0];
        List<String> examples = EXAMPLES.get(root);
        if (examples == null) {
            return;
        }
        source.sendSuccess(() -> Component.literal("Examples (click to use):").withStyle(ChatFormatting.GOLD), false);
        for (String example : examples) {
            String typed = "/" + example;
            source.sendSuccess(() -> Component.literal("  " + typed).withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent.SuggestCommand(typed))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to put this in the chat box")))),
                false);
        }
    }
}
