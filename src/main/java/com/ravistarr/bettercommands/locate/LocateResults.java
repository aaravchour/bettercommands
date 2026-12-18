package com.ravistarr.bettercommands.locate;

import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrTagArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/** The /locate result message: vanilla's text and clickable coordinates, plus which way to head. */
public final class LocateResults {
    private static final String[] COMPASS = {
        "north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};

    private LocateResults() {
    }

    /** The compass direction from one block to another, ignoring height. North is -Z, east is +X. */
    public static String direction(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        if (dx == 0 && dz == 0) {
            return "here";
        }
        double degrees = Math.toDegrees(Math.atan2(dx, -dz));
        return COMPASS[Math.floorMod((int) Math.round(degrees / 45), 8)];
    }

    /** Distance as vanilla reports it, in doubles so it can't overflow at very long ranges. */
    public static int distance(BlockPos from, BlockPos to, boolean includeY) {
        double dx = to.getX() - from.getX();
        double dy = includeY ? to.getY() - from.getY() : 0;
        double dz = to.getZ() - from.getZ();
        return (int) Math.floor(Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    public static int show(CommandSourceStack source, ResourceOrTagArgument.Result<?> name, BlockPos from,
                           Pair<BlockPos, ? extends Holder<?>> found, String successKey, boolean includeY) {
        String foundName = name.unwrap().left().isPresent()
            ? name.asPrintable()
            : name.asPrintable() + " (" + found.getSecond().getRegisteredName() + ")";
        BlockPos to = found.getFirst();
        int distance = distance(from, to, includeY);
        String y = includeY ? String.valueOf(to.getY()) : "~";
        Component coordinates = ComponentUtils.wrapInSquareBrackets(
                Component.translatable("chat.coordinates", to.getX(), y, to.getZ()))
            .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.SuggestCommand("/tp @s " + to.getX() + " " + y + " " + to.getZ()))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.coordinates.tooltip"))));
        String direction = direction(from, to);
        MutableComponent message = Component.translatable(successKey, foundName, coordinates, distance);
        if (!direction.equals("here")) {
            message.append(Component.literal(" Head " + direction + ".").withStyle(ChatFormatting.GRAY));
        }
        source.sendSuccess(() -> message, false);
        return distance;
    }
}
