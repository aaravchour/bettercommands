package com.ravistarr.bettercommands.usability;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.ravistarr.bettercommands.give.ItemCommandWriter;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Set;

/**
 * {@code /bettercommands copy}: turns what the player looks at into a command that recreates it.
 * An entity becomes {@code /summon}, a block {@code /setblock}, and with neither in sight the held
 * item becomes {@code /give}.
 */
public final class CopyLookedAt {
    private static final double RANGE = 32;
    private static final SimpleCommandExceptionType NOTHING = new SimpleCommandExceptionType(Component.literal(
        "Look at an entity or a block, or hold an item, to copy it as a command"));

    /** Entity data that belongs to this one entity, its position or its moment, not to what it is. */
    private static final Set<String> TRANSIENT_ENTITY_KEYS = Set.of(
        "UUID", "Pos", "Motion", "FallDistance", "fall_distance", "Air", "OnGround", "PortalCooldown",
        "Brain", "HurtTime", "HurtByTimestamp", "DeathTime", "Fire", "Paper", "Spigot.ticksLived",
        "last_hurt_by_mob", "last_hurt_by_player", "last_hurt_by_player_memory_time", "ticks_since_last_hurt_by_mob",
        "sleeping_pos", "current_impulse_context_reset_grace_time", "ignore_fall_damage_from_current_explosion",
        "current_explosion_impact_pos");

    private CopyLookedAt() {
    }

    public static int copy(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        net.minecraft.core.HolderLookup.Provider registries = source.getServer().registryAccess();
        String command = lookedAt(player, registries);
        if (command == null) {
            if (player.getMainHandItem().isEmpty()) {
                throw NOTHING.create();
            }
            command = ItemCommandWriter.giveCommand(player.getMainHandItem(), registries);
        }
        sendCopyButton(source, "/" + command);
        return 1;
    }

    /** The command for the entity or block in the player's sight, or null if there is neither. */
    static String lookedAt(ServerPlayer player, HolderGetter.Provider registries) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(RANGE));
        HitResult block = player.pick(RANGE, 1, false);
        double blockDistance = block.getType() == HitResult.Type.MISS ? RANGE * RANGE
            : block.getLocation().distanceToSqr(eye);
        AABB area = player.getBoundingBox().expandTowards(player.getViewVector(1).scale(RANGE)).inflate(1);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eye, end, area,
            e -> !e.isSpectator() && e != player, blockDistance);
        if (entity != null) {
            return summonCommand(entity.getEntity(), registries);
        }
        if (block instanceof BlockHitResult hit && block.getType() == HitResult.Type.BLOCK) {
            return setblockCommand(player, hit.getBlockPos(), registries);
        }
        return null;
    }

    public static String summonCommand(Entity entity, HolderGetter.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        entity.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        TRANSIENT_ENTITY_KEYS.forEach(tag::remove);
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        return "summon " + id + " " + coordinates(entity.getX(), entity.getY(), entity.getZ())
            + (tag.isEmpty() ? "" : " " + tag);
    }

    public static String setblockCommand(ServerPlayer player, BlockPos pos, HolderGetter.Provider registries) {
        BlockState state = player.level().getBlockState(pos);
        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        String nbt = "";
        if (blockEntity != null) {
            CompoundTag tag = blockEntity.saveWithoutMetadata(registries);
            if (!tag.isEmpty()) {
                nbt = tag.toString();
            }
        }
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " "
            + BlockStateParser.serialize(state) + nbt;
    }

    private static String coordinates(double x, double y, double z) {
        return String.format(Locale.ROOT, "%.2f %.2f %.2f", x, y, z);
    }

    /** A green [Copy] button for the command, with a warning when it's too long for chat. */
    public static void sendCopyButton(CommandSourceStack source, String command) {
        Component button = Component.literal("[Copy " + command.substring(1, command.indexOf(' ')) + " command]")
            .withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.CopyToClipboard(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal(command))));
        source.sendSuccess(() -> Component.empty().append(button).append(" " + command.length() + " characters"),
            false);
        if (command.length() > ItemCommandWriter.CHAT_LIMIT) {
            source.sendSuccess(() -> Component.literal("That's longer than chat allows ("
                + ItemCommandWriter.CHAT_LIMIT + "). Paste it into a command block instead.")
                .withStyle(ChatFormatting.YELLOW), false);
        }
    }
}
